import { fireEvent, render, screen } from '@testing-library/angular';
import { CAT_PHRASES, OfficeCat } from './office-cat';

describe('OfficeCat', () => {
  afterEach(() => vi.useRealTimers());

  it('says something new each time it is petted, then falls asleep again', async () => {
    const { fixture } = await render(OfficeCat);
    vi.useFakeTimers();
    const cat = screen.getByRole('button', { name: 'Погладити кота' });
    const speech = screen.getByRole('status');
    expect(speech.textContent).toBe('');

    let previous = '';
    for (let i = 0; i < 20; i++) {
      fireEvent.click(cat);
      fixture.detectChanges();
      expect(CAT_PHRASES).toContain(speech.textContent);
      expect(speech.textContent).not.toBe(previous);
      previous = speech.textContent ?? '';
    }
    expect(cat).toHaveClass('awake');

    vi.advanceTimersByTime(4000);
    fixture.detectChanges();
    expect(cat).not.toHaveClass('awake');
  });
});
