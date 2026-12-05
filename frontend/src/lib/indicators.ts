export interface IndicatorPoint {
  time: number;
  value: number;
}

export function movingAverage(values: number[], period = 20): (number | null)[] {
  let sum = 0;
  return values.map((value, index) => {
    sum += value;
    if (index >= period) sum -= values[index - period];
    return index >= period - 1 ? sum / period : null;
  });
}

export function bollinger(values: number[], period = 20, multiplier = 2) {
  const middle = movingAverage(values, period);
  const upper: (number | null)[] = [];
  const lower: (number | null)[] = [];
  values.forEach((_, index) => {
    const avg = middle[index];
    if (avg === null) {
      upper.push(null);
      lower.push(null);
      return;
    }
    const slice = values.slice(index - period + 1, index + 1);
    const variance = slice.reduce((sum, value) => sum + (value - avg) ** 2, 0) / period;
    const deviation = Math.sqrt(variance) * multiplier;
    upper.push(avg + deviation);
    lower.push(avg - deviation);
  });
  return { upper, middle, lower };
}
