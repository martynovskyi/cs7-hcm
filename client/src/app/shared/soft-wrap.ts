import { CdkTextareaAutosize } from '@angular/cdk/text-field';
import { Directive, ElementRef, inject } from '@angular/core';
import { NgControl } from '@angular/forms';

// A single-line field that shows long text on several lines and grows with it: put it on a <textarea> with a form
// control. As in an <input>, Enter submits the form and the value has no line breaks.
@Directive({
  selector: 'textarea[appSoftWrap]',
  hostDirectives: [CdkTextareaAutosize],
  host: { '(keydown.enter)': 'submit($event)', '(input)': 'joinLines()' },
})
export class SoftWrap {
  private readonly textarea = inject<ElementRef<HTMLTextAreaElement>>(ElementRef).nativeElement;
  private readonly control = inject(NgControl);

  protected submit(event: Event): void {
    // Enter also confirms a word in an input method.
    if ((event as KeyboardEvent).isComposing) return;
    event.preventDefault();
    this.textarea.form?.requestSubmit();
  }

  // Line breaks can still be pasted.
  protected joinLines(): void {
    const { value } = this.textarea;
    if (/[\r\n]/.test(value)) this.control.control?.setValue(value.replace(/\s*[\r\n]+\s*/g, ' '));
  }
}
