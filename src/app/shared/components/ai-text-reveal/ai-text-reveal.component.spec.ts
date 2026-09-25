import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { AiTextRevealComponent } from './ai-text-reveal.component';

describe('AiTextRevealComponent', () => {
  let component: AiTextRevealComponent;
  let fixture: ComponentFixture<AiTextRevealComponent>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [AiTextRevealComponent],
    });
  });

  function createComponent(text: string, stepMs = 45) {
    fixture = TestBed.createComponent(AiTextRevealComponent);
    component = fixture.componentInstance;
    fixture.componentRef.setInput('fullText', text);
    fixture.componentRef.setInput('stepMs', stepMs);
    fixture.detectChanges();
    return fixture;
  }

  it('renders accessible full text in screen reader node immediately', fakeAsync(() => {
    const fix = createComponent('Texto de resumen completo');
    tick(0);
    fix.detectChanges();

    const srOnly = fix.nativeElement.querySelector('.syn-sr-only');
    expect(srOnly.textContent).toBe('Texto de resumen completo');

    tick(500);
  }));

  it('reveals text progressively with cursor and finishes without cursor', fakeAsync(() => {
    const fix = createComponent('Hola equipo de Ticks');
    tick(0);
    fix.detectChanges();

    let cursor = fix.nativeElement.querySelector('.ai-text-reveal__cursor');
    expect(cursor).toBeTruthy();

    tick(500);
    fix.detectChanges();

    cursor = fix.nativeElement.querySelector('.ai-text-reveal__cursor');
    expect(cursor).toBeFalsy();

    const visibleContent = fix.nativeElement.querySelector('.ai-text-reveal__content');
    expect(visibleContent.textContent?.trim()).toBe('Hola equipo de Ticks');
  }));

  it('emits completed when text reveal is finished', fakeAsync(() => {
    const fix = createComponent('Dos palabras');
    const completedSpy = jest.fn();
    component.completed.subscribe(completedSpy);

    tick(0);
    fix.detectChanges();
    expect(completedSpy).not.toHaveBeenCalled();

    tick(300);
    fix.detectChanges();
    expect(completedSpy).toHaveBeenCalledTimes(1);
  }));

  it('reveals immediately without animation when prefers-reduced-motion is enabled', fakeAsync(() => {
    window.matchMedia = jest.fn().mockImplementation(query => ({
      matches: query === '(prefers-reduced-motion: reduce)',
      media: query,
      onchange: null,
      addListener: jest.fn(),
      removeListener: jest.fn(),
      addEventListener: jest.fn(),
      removeEventListener: jest.fn(),
      dispatchEvent: jest.fn(),
    }));

    const fix = createComponent('Texto sin animacion');
    tick(0);
    fix.detectChanges();

    const cursor = fix.nativeElement.querySelector('.ai-text-reveal__cursor');
    expect(cursor).toBeFalsy();
    const visibleContent = fix.nativeElement.querySelector('.ai-text-reveal__content');
    expect(visibleContent.textContent?.trim()).toBe('Texto sin animacion');
  }));
});
