import {
  Component,
  ChangeDetectionStrategy,
  input,
  output,
  contentChildren,
  computed,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { StepperStepDirective } from './stepper-step.directive';

@Component({
  selector: 'app-stepper',
  standalone: true,
  imports: [CommonModule, StepperStepDirective],
  templateUrl: './stepper.component.html',
  styleUrl: './stepper.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StepperComponent {
  readonly steps = input.required<string[]>();
  readonly currentStep = input(1);
  readonly stepChange = output<number>();

  readonly stepTemplates = contentChildren(StepperStepDirective);

  readonly totalSteps = computed(() => this.steps().length);

  readonly activeTemplate = computed(() =>
    this.stepTemplates().find(s => s.stepIndex === this.currentStep())
  );

  next(): void {
    const next = Math.min(this.currentStep() + 1, this.totalSteps());
    this.stepChange.emit(next);
  }

  previous(): void {
    const prev = Math.max(this.currentStep() - 1, 1);
    this.stepChange.emit(prev);
  }

  goToStep(index: number): void {
    if (index >= 1 && index <= this.totalSteps()) {
      this.stepChange.emit(index);
    }
  }
}
