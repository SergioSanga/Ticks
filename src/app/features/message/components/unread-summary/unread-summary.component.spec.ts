import { ComponentFixture, TestBed } from '@angular/core/testing';
import { UnreadSummaryComponent } from './unread-summary.component';
import { UnreadSummary } from '../../models/message-dto.model';

describe('UnreadSummaryComponent', () => {
  let fixture: ComponentFixture<UnreadSummaryComponent>;
  let component: UnreadSummaryComponent;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [UnreadSummaryComponent],
    });
    fixture = TestBed.createComponent(UnreadSummaryComponent);
    component = fixture.componentInstance;
  });

  it('renders nothing when there is 0 unread, no summary, no loading and no error', () => {
    fixture.detectChanges();
    const root = fixture.nativeElement.querySelector('.unread-summary');
    expect(root).toBeFalsy();
  });

  it('shows unread count without summarize button when unreadCount is 1', () => {
    fixture.componentRef.setInput('unreadCount', 1);
    fixture.detectChanges();

    const banner = fixture.nativeElement.querySelector('.unread-summary__banner');
    expect(banner).toBeTruthy();
    expect(banner.textContent).toContain('1 mensaje no leído');

    const button = fixture.nativeElement.querySelector('.unread-summary__action-btn');
    expect(button).toBeFalsy();
  });

  it('shows summarize button with Sparkles icon when unreadCount is >= 2 and emits event', () => {
    fixture.componentRef.setInput('unreadCount', 12);
    fixture.detectChanges();

    const banner = fixture.nativeElement.querySelector('.unread-summary__banner');
    expect(banner.textContent).toContain('12 mensajes no leídos');

    const button = fixture.nativeElement.querySelector('.unread-summary__action-btn');
    expect(button).toBeTruthy();
    expect(button.textContent).toContain('Resumir con IA');

    const icon = button.querySelector('app-ai-icon');
    expect(icon).toBeTruthy();

    const emitSpy = jest.fn();
    component.summarizeRequested.subscribe(emitSpy);
    button.click();
    expect(emitSpy).toHaveBeenCalledTimes(1);
  });

  it('shows loading state with spinner and text during summary generation', () => {
    fixture.componentRef.setInput('isLoading', true);
    fixture.detectChanges();

    const loading = fixture.nativeElement.querySelector('.unread-summary__loading');
    expect(loading).toBeTruthy();
    expect(loading.textContent).toContain('Generando resumen…');

    const spinner = loading.querySelector('.syn-spinner');
    expect(spinner).toBeTruthy();
  });

  it('shows error message with alert icon and close button', () => {
    fixture.componentRef.setInput('error', 'No se pudo generar el resumen');
    fixture.detectChanges();

    const errorEl = fixture.nativeElement.querySelector('.unread-summary__error');
    expect(errorEl).toBeTruthy();
    expect(errorEl.textContent).toContain('No se pudo generar el resumen');

    const closeBtn = errorEl.querySelector('button');
    expect(closeBtn).toBeTruthy();

    const closedSpy = jest.fn();
    component.closed.subscribe(closedSpy);
    closeBtn.click();
    expect(closedSpy).toHaveBeenCalledTimes(1);
  });

  it('renders summary card with typewriter reveal and first unread button', () => {
    const summaryData: UnreadSummary = {
      conversationId: 'conv-1',
      unreadCount: 12,
      summarizedCount: 12,
      firstUnreadMessageId: 'msg-start',
      summary: 'El equipo debatió problemas con Docker.',
    };

    fixture.componentRef.setInput('summary', summaryData);
    fixture.componentRef.setInput('firstUnreadMessageId', 'msg-start');
    fixture.componentRef.setInput('summarizedCount', 12);
    fixture.detectChanges();

    const card = fixture.nativeElement.querySelector('.unread-summary__card');
    expect(card).toBeTruthy();

    const title = card.querySelector('.unread-summary__card-title');
    expect(title.textContent).toContain('Resumen con IA');

    const meta = card.querySelector('.unread-summary__card-meta');
    expect(meta.textContent).toContain('12 mensajes resumidos');

    const textReveal = card.querySelector('app-ai-text-reveal');
    expect(textReveal).toBeTruthy();

    const goBtn = card.querySelector('.unread-summary__card-footer button');
    expect(goBtn.textContent).toContain('Ir al primer mensaje no leído');

    const goSpy = jest.fn();
    component.goToFirstUnread.subscribe(goSpy);
    goBtn.click();
    expect(goSpy).toHaveBeenCalledWith('msg-start');
  });
});
