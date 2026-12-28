import { ChangeDetectionStrategy, ChangeDetectorRef, Component, Injectable, booleanAttribute, inject, input } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  type ControlValueAccessor,
  FormControl,
  NG_VALIDATORS,
  NG_VALUE_ACCESSOR,
  ReactiveFormsModule,
  type ValidationErrors,
  type Validator,
} from '@angular/forms';
import {
  DateAdapter,
  MAT_DATE_FORMATS,
  MAT_DATE_LOCALE,
  type MatDateFormats,
  NativeDateAdapter,
} from '@angular/material/core';
import {
  MatDatepicker,
  MatDatepickerInput,
  MatDatepickerIntl,
  MatDatepickerToggle,
  MatDatepickerToggleIcon,
} from '@angular/material/datepicker';
import { MatFormField, MatSuffix } from '@angular/material/form-field';
import { MatIcon } from '@angular/material/icon';
import { MatInput } from '@angular/material/input';
import { toIsoDate } from './format-date';

// Without separators it can also be typed on a phone keypad that has only digits.
const TYPED_DATE = /^(\d{1,2})[.,/\- ](\d{1,2})[.,/\- ](\d{4})$|^(\d{2})(\d{2})(\d{4})$/;

// The one from Angular reads typed dates the American way, month first.
@Injectable()
class UkDateAdapter extends NativeDateAdapter {
  override parse(value: unknown): Date | null {
    const text = typeof value === 'string' ? value.trim() : '';
    if (!text) return null;
    const parts = TYPED_DATE.exec(text)?.slice(1).filter((part) => part !== undefined);
    if (!parts) return this.invalid();
    const [day, month, year] = parts.map(Number);
    const date = new Date(year, month - 1, day);
    // Date turns 31.02 into a day in March.
    const exists = date.getFullYear() === year && date.getMonth() === month - 1 && date.getDate() === day;
    return exists ? date : this.invalid();
  }

  // Not every browser knows it from the locale.
  override getFirstDayOfWeek(): number {
    return 1;
  }

  // One letter is not enough: «П» is both Monday and Friday.
  override getDayOfWeekNames(style: 'long' | 'short' | 'narrow'): string[] {
    return super.getDayOfWeekNames(style === 'narrow' ? 'short' : style);
  }
}

@Injectable()
class UkDatepickerIntl extends MatDatepickerIntl {
  override calendarLabel = 'Календар';
  override openCalendarLabel = 'Відкрити календар';
  override closeCalendarLabel = 'Закрити календар';
  override prevMonthLabel = 'Попередній місяць';
  override nextMonthLabel = 'Наступний місяць';
  override prevYearLabel = 'Попередній рік';
  override nextYearLabel = 'Наступний рік';
  override prevMultiYearLabel = 'Попередні 24 роки';
  override nextMultiYearLabel = 'Наступні 24 роки';
  override switchToMonthViewLabel = 'Обрати дату';
  override switchToMultiYearViewLabel = 'Обрати місяць і рік';
}

const FORMATS: MatDateFormats = {
  parse: { dateInput: null },
  display: {
    dateInput: { day: '2-digit', month: '2-digit', year: 'numeric' },
    monthYearLabel: { month: 'short', year: 'numeric' },
    dateA11yLabel: { day: 'numeric', month: 'long', year: 'numeric' },
    monthYearA11yLabel: { month: 'long', year: 'numeric' },
  },
};

// A date that can be typed or chosen in a calendar, for use with `formControlName`. The value is a string
// like `1990-05-01`, as in the API, or '' when empty. Text that is not a date gives '' and the error `date`.
@Component({
  selector: 'app-date-field',
  imports: [
    ReactiveFormsModule,
    MatFormField,
    MatSuffix,
    MatInput,
    MatIcon,
    MatDatepicker,
    MatDatepickerInput,
    MatDatepickerToggle,
    MatDatepickerToggleIcon,
  ],
  providers: [
    { provide: NG_VALUE_ACCESSOR, useExisting: DateField, multi: true },
    { provide: NG_VALIDATORS, useExisting: DateField, multi: true },
    { provide: MAT_DATE_LOCALE, useValue: 'uk-UA' },
    { provide: MAT_DATE_FORMATS, useValue: FORMATS },
    { provide: DateAdapter, useClass: UkDateAdapter },
    { provide: MatDatepickerIntl, useClass: UkDatepickerIntl },
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <mat-form-field class="compact-field">
      <input
        matInput
        [formControl]="control"
        [matDatepicker]="picker"
        [min]="min"
        [required]="required()"
        [attr.aria-label]="label()"
        placeholder="ДД.ММ.РРРР"
        inputmode="numeric"
        autocomplete="off"
        (blur)="touched()"
      />
      <mat-datepicker-toggle matIconSuffix [for]="picker" [aria-label]="'Відкрити календар: ' + label()">
        <mat-icon matDatepickerToggleIcon>calendar_month</mat-icon>
      </mat-datepicker-toggle>
      <mat-datepicker #picker />
    </mat-form-field>
  `,
  styles: ':host { display: block; }',
})
export class DateField implements ControlValueAccessor, Validator {
  readonly label = input.required<string>();
  readonly required = input(false, { transform: booleanAttribute });

  // The server accepts no earlier dates either.
  protected readonly min = new Date(1900, 0, 1);
  protected readonly control = new FormControl<Date | null>(null);
  private readonly changeDetector = inject(ChangeDetectorRef);
  protected touched: () => void = () => undefined;
  private changed: (value: string) => void = () => undefined;

  constructor() {
    this.control.valueChanges
      .pipe(takeUntilDestroyed())
      .subscribe((date) => this.changed(date ? toIsoDate(date) : ''));
  }

  writeValue(value: string | null): void {
    const [year, month, day] = (value ?? '').split('-').map(Number);
    this.control.setValue(value ? new Date(year, month - 1, day) : null, { emitEvent: false });
  }

  registerOnChange(changed: (value: string) => void): void {
    this.changed = changed;
  }

  registerOnTouched(touched: () => void): void {
    this.touched = touched;
  }

  setDisabledState(disabled: boolean): void {
    if (disabled) this.control.disable({ emitEvent: false });
    else this.control.enable({ emitEvent: false });
    this.changeDetector.markForCheck();
  }

  validate(): ValidationErrors | null {
    return this.control.hasError('matDatepickerParse') ? { date: true } : null;
  }
}
