import { ComponentFixture, TestBed } from '@angular/core/testing';
import { AiIconComponent } from './ai-icon.component';

describe('AiIconComponent', () => {
  let fixture: ComponentFixture<AiIconComponent>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [AiIconComponent],
    });
    fixture = TestBed.createComponent(AiIconComponent);
    fixture.detectChanges();
  });

  it('renders SVG icon with aria-hidden', () => {
    const svg = fixture.nativeElement.querySelector('svg');
    expect(svg).toBeTruthy();
    expect(svg.getAttribute('aria-hidden')).toBe('true');
    expect(svg.classList.contains('ai-icon')).toBe(true);
  });
});
