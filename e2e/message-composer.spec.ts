import { expect, Locator, Page, test } from '@playwright/test';

async function mockMessages(page: Page) {
  const user = { id: 'user-1', name: 'Ada', username: 'ada', email: 'ada@example.test' };
  const workspace = { id: 'workspace-1', name: 'Composer Workspace', role: 'OWNER' };
  const messages = [
    {
      id: 'root',
      conversationId: 'channel-1',
      workspaceId: workspace.id,
      userId: user.id,
      parentId: null as string | null,
      content: 'Original message',
      messageType: 'TEXT',
      createdAt: '2026-09-14T10:00:00',
      updatedAt: '2026-09-14T10:00:00',
      pinned: true,
      contentDeleted: false,
      edited: false,
      files: [],
      replyCount: 0,
    },
  ];
  let sends = 0;
  let reactions = 0;
  await page.addInitScript(() => {
    localStorage.setItem('auth_token', 'browser-test-token');
    localStorage.setItem('selected_workspace_id', JSON.stringify('workspace-1'));
  });
  await page.route('**/api/v1/**', async route => {
    const request = route.request();
    const path = new URL(request.url()).pathname;
    if (path === '/api/v1/users/me') return route.fulfill({ json: user });
    if (path === '/api/v1/workspaces') return route.fulfill({ json: [workspace] });
    if (path.endsWith('/members'))
      return route.fulfill({
        json: [
          {
            id: 'member-1',
            userId: user.id,
            name: user.name,
            username: user.username,
            role: 'OWNER',
            roleName: 'OWNER',
            isActive: true,
          },
        ],
      });
    if (path === '/api/v1/channels')
      return route.fulfill({
        json: [
          {
            id: 'channel-1',
            name: 'general',
            description: '',
            visibility: 'PUBLIC',
            createdBy: user.id,
            createdAt: '2026-09-01T10:00:00',
            updatedAt: '2026-09-01T10:00:00',
          },
        ],
      });
    if (/\/reactions(?:\/[^/]+)?$/.test(path)) {
      reactions++;
      return route.fulfill({ json: [] });
    }
    if (path.endsWith('/messages') || path.endsWith('/replies')) {
      const parentId = path.endsWith('/replies') ? path.split('/').at(-2)! : null;
      if (request.method() === 'POST') {
        sends++;
        const message = {
          ...messages[0],
          id: `sent-${sends}`,
          parentId,
          pinned: false,
          content: request.postDataJSON().content,
        };
        messages.push(message);
        return route.fulfill({ json: message });
      }
      return route.fulfill({ json: messages.filter(message => message.parentId === parentId) });
    }
    if (path.endsWith('/pins'))
      return route.fulfill({
        json: { messages: [messages[0]], totalCount: 1, hasMore: false, canManage: true },
      });
    if (path.includes('/notifications'))
      return route.fulfill({ json: { content: [], totalElements: 0, last: true } });
    return route.fulfill({ json: [] });
  });
  await page.goto('/messages?channelId=channel-1');
  await expect(page.locator('app-message-composer')).toBeVisible();
  return { sends: () => sends, reactions: () => reactions, messages };
}

async function selectText(editor: Locator, start = 0, end?: number) {
  await editor.evaluate(
    (element, offsets) => {
      const node = element.firstChild!;
      const range = document.createRange();
      range.setStart(node, offsets.start);
      range.setEnd(node, offsets.end ?? node.textContent!.length);
      const selection = window.getSelection()!;
      selection.removeAllRanges();
      selection.addRange(range);
      document.dispatchEvent(new Event('selectionchange'));
    },
    { start, end }
  );
}

for (const [format, selector] of [
  ['Negrita', 'strong'],
  ['Cursiva', 'em'],
  ['Tachado', 'del'],
  ['Código', 'code'],
  ['Cita', 'blockquote'],
  ['Lista', 'ul li'],
  ['Lista numerada', 'ol li'],
]) {
  test(`${format} persists after sending and reloading in chat and thread`, async ({ page }) => {
    const api = await mockMessages(page);
    const composer = page.locator('app-message-composer');
    let editor = composer.getByRole('textbox');
    await editor.fill('Formatted message');
    await selectText(editor);
    await composer.getByTitle(format, { exact: true }).click();
    await composer.getByRole('button', { name: 'Enviar mensaje' }).click();
    await expect(
      page.locator('[data-message-id="sent-1"] .message__body').locator(selector)
    ).toHaveText('Formatted message');
    await page.reload();
    const sent = page.locator('[data-message-id="sent-1"]');
    await expect(sent.locator('.message__body').locator(selector)).toHaveText('Formatted message');
    await sent.hover();
    await sent.getByRole('button', { name: 'Responder en hilo' }).click();
    const thread = page.locator('app-thread-panel');
    editor = thread.getByRole('textbox');
    await editor.fill('Formatted reply');
    await selectText(editor);
    await thread.getByTitle(format, { exact: true }).click();
    await editor.press('Enter');
    await expect(
      thread.locator('[data-message-id="sent-2"] .message__body').locator(selector)
    ).toHaveText('Formatted reply');
    await page.reload();
    await page.locator('[data-message-id="sent-1"]').hover();
    await page
      .locator('[data-message-id="sent-1"]')
      .getByRole('button', { name: 'Responder en hilo' })
      .click();
    await expect(
      thread.locator('[data-message-id="sent-2"] .message__body').locator(selector)
    ).toHaveText('Formatted reply');
    await expect(page.locator('app-message-list [data-message-id="sent-2"]')).toHaveCount(0);
    expect(api.sends()).toBe(2);
  });
}

test('preserves partial selection, combines formats and sends once with keyboard', async ({
  page,
}) => {
  const api = await mockMessages(page);
  const editor = page.getByRole('textbox', { name: 'Escribe un mensaje' });
  await editor.fill('before middle after');
  await selectText(editor, 7, 13);
  await page.getByTitle('Negrita', { exact: true }).click();
  await page.getByTitle('Cursiva', { exact: true }).focus();
  await page.keyboard.press('Enter');
  await expect(editor.locator('b i, i b')).toHaveText('middle');
  await editor.press('End');
  await editor.press('Shift+Enter');
  await editor.pressSequentially('new line');
  expect(api.sends()).toBe(0);
  await editor.press('Enter');
  await editor.press('Enter');
  await expect(page.locator('[data-message-id="sent-1"]')).toContainText('new line');
  expect(api.sends()).toBe(1);
  await page.reload();
  await expect(
    page.locator('[data-message-id="sent-1"]').locator('strong em, em strong')
  ).toHaveText('middle');
});

test('inserts mentions after text once using mouse and keyboard, then emoji at the cursor', async ({
  page,
}) => {
  const api = await mockMessages(page);
  const editor = page.getByRole('textbox', { name: 'Escribe un mensaje' });
  await editor.fill('hello @ad');
  await page.getByRole('option').getByRole('button').click();
  await editor.pressSequentially('and @ad');
  await editor.press('ArrowDown');
  await editor.press('Tab');
  await expect(editor).toHaveText('hello @ada and @ada\u00a0');
  await page.getByRole('button', { name: 'Emoji', exact: true }).click();
  await page.getByRole('button', { name: 'Reaccionar con 😀', exact: true }).click();
  await editor.press('Enter');
  await expect(page.locator('[data-message-id="sent-1"]')).toContainText('hello @ada and @ada 😀');
  expect(api.sends()).toBe(1);
  expect(api.messages[1].content).not.toContain('@@');
});

test('reactions from SVG, keyboard and picker do not open threads or unpin messages', async ({
  page,
}) => {
  const api = await mockMessages(page);
  const root = page.locator('[data-message-id="root"]');
  await root.hover();
  await root.getByRole('button', { name: 'Añadir reacción' }).locator('svg').click();
  await expect(page.locator('app-thread-panel')).toHaveCount(0);
  await root.getByRole('button', { name: 'Reaccionar con 😀', exact: true }).focus();
  await page.keyboard.press('Enter');
  await expect(
    root.getByRole('button', { name: 'Reaccionar con 😀 1', exact: true })
  ).toBeVisible();
  await root.getByRole('button', { name: 'Reaccionar con 😀 1', exact: true }).click();
  await expect(page.locator('app-thread-panel')).toHaveCount(0);
  await expect(root).toContainText('Fijado');
  await expect.poll(api.reactions).toBe(2);
  await root.hover();
  await root.getByRole('button', { name: 'Responder en hilo' }).click();
  await expect(page.getByRole('complementary', { name: 'Hilo', exact: true })).toBeVisible();
});

test('all attachment controls open the appropriate file selector', async ({ page }) => {
  await mockMessages(page);
  for (const [name, accept] of [
    ['Añadir', ''],
    ['Adjuntar archivo', ''],
    ['Imagen', 'image/*'],
    ['Adjuntar audio', 'audio/*'],
  ]) {
    const chooser = page.waitForEvent('filechooser');
    await page.getByRole('button', { name, exact: true }).click();
    expect(await (await chooser).element().getAttribute('accept')).toBe(accept);
  }
});

test('toggles inline formatting before typing and supports undo', async ({ page }) => {
  await mockMessages(page);
  const editor = page.getByRole('textbox', { name: 'Escribe un mensaje' });
  await editor.focus();
  await editor.press('Control+b');
  await editor.pressSequentially('bold');
  await editor.press('Control+b');
  await editor.pressSequentially(' plain');
  await editor.press('Control+z');
  await expect(editor).toContainText('bold');
  await editor.press('Control+Shift+z');
  await editor.press('Enter');
  const body = page.locator('[data-message-id="sent-1"] .message__body');
  await expect(body.locator('strong')).toHaveText('bold');
  await expect(body).toContainText('plain');
});

test('types code at an empty cursor and inserts emoji in the middle without losing the suffix', async ({
  page,
}, testInfo) => {
  await mockMessages(page);
  const editor = page.getByRole('textbox', { name: 'Escribe un mensaje' });
  await page.getByTitle('Código', { exact: true }).click();
  await editor.pressSequentially('const x = 1');
  await editor.press('Enter');
  await expect(page.locator('[data-message-id="sent-1"] code')).toHaveText('const x = 1');
  await editor.fill('before after');
  await selectText(editor, 7, 7);
  await page.getByRole('button', { name: 'Emoji', exact: true }).click();
  await page.getByRole('button', { name: 'Reaccionar con 😀', exact: true }).click();
  await expect(editor).toHaveText('before 😀after');
  await editor.press('Enter');
  await page.screenshot({ path: testInfo.outputPath('composer-interactions.png'), fullPage: true });
});
