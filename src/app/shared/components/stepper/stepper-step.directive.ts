import { Directive, TemplateRef, Input } from '@angular/core';

@Directive({
  selector: '[appStepperStep]',
  standalone: true,
})
export class StepperStepDirective {
  @Input('appStepperStep') stepIndex!: number;

  constructor(public templateRef: TemplateRef<unknown>) {}
}
