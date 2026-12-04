import { TestBed } from '@angular/core/testing';
import { ButtonComponent } from './button.component';

describe('ButtonComponent', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ButtonComponent],
    }).compileComponents();
  });

  function create(): ReturnType<typeof TestBed.createComponent<ButtonComponent>> {
    return TestBed.createComponent(ButtonComponent);
  }

  it('should create', () => {
    const fixture = create();
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('should render a native button with default variant and size classes', () => {
    const fixture = create();
    fixture.detectChanges();
    const button = fixture.nativeElement.querySelector('button');
    expect(button.classList).toContain('app-button');
    expect(button.classList).toContain('app-button--primary');
    expect(button.classList).toContain('app-button--md');
  });

  it('should apply variant, size and full width modifiers', () => {
    const fixture = create();
    fixture.componentRef.setInput('variant', 'danger');
    fixture.componentRef.setInput('size', 'lg');
    fixture.componentRef.setInput('fullWidth', true);
    fixture.detectChanges();
    const button = fixture.nativeElement.querySelector('button');
    expect(button.classList).toContain('app-button--danger');
    expect(button.classList).toContain('app-button--lg');
    expect(button.classList).toContain('app-button--full');
  });

  it('should set the button type attribute', () => {
    const fixture = create();
    fixture.componentRef.setInput('type', 'submit');
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('button').type).toBe('submit');
  });

  it('should disable the button when disabled input is true', () => {
    const fixture = create();
    fixture.componentRef.setInput('disabled', true);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('button').disabled).toBe(true);
  });

  it('should show the spinner and hide the label while loading', () => {
    const fixture = create();
    fixture.componentRef.setInput('loading', true);
    fixture.detectChanges();
    const button = fixture.nativeElement;
    expect(button.querySelector('.app-button__spinner')).not.toBeNull();
    expect(
      button.querySelector('.app-button__label').classList.contains('app-button__label--hidden')
    ).toBe(true);
  });

  it('should not render the spinner when not loading', () => {
    const fixture = create();
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('.app-button__spinner')).toBeNull();
  });
});
