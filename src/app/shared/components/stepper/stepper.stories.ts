import type { Meta, StoryObj } from '@storybook/angular';
import { StepperComponent } from './stepper.component';
import { StepperStepDirective } from './stepper-step.directive';

const meta: Meta<StepperComponent> = {
  title: 'Shared/Stepper',
  component: StepperComponent,
  tags: ['autodocs'],
  argTypes: {
    currentStep: {
      control: { type: 'number', min: 1, max: 3, step: 1 },
    },
  },
  args: {
    steps: ['Paso 1', 'Paso 2', 'Paso 3'],
    currentStep: 1,
  },
  render: (args) => ({
    props: args,
    moduleMetadata: {
      imports: [StepperStepDirective],
    },
    template: `
      <app-stepper [steps]="steps" [currentStep]="currentStep">
        <ng-template [appStepperStep]="1">
          <p>Contenido del primer paso.</p>
        </ng-template>
        <ng-template [appStepperStep]="2">
          <p>Contenido del segundo paso.</p>
        </ng-template>
        <ng-template [appStepperStep]="3">
          <p>Contenido del tercer paso.</p>
        </ng-template>
      </app-stepper>
    `,
  }),
};
export default meta;

type Story = StoryObj<StepperComponent>;

export const Step1: Story = { args: { currentStep: 1 } };
export const Step2: Story = { args: { currentStep: 2 } };
export const Step3: Story = { args: { currentStep: 3 } };
