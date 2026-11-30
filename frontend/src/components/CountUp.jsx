import { useEffect, useRef, useState } from "react";

/** Animated number counter — counts up from 0 to `value` on mount/update. */
export default function CountUp({ value, duration = 900 }) {
  const [display, setDisplay] = useState(0);
  const raf = useRef(null);
  const from = useRef(0);

  useEffect(() => {
    const start = performance.now();
    const target = Number(value) || 0;
    const initial = from.current;
    const tick = (now) => {
      const p = Math.min(1, (now - start) / duration);
      const eased = 1 - Math.pow(1 - p, 3);
      setDisplay(Math.round(initial + (target - initial) * eased));
      if (p < 1) {
        raf.current = requestAnimationFrame(tick);
      } else {
        from.current = target;
      }
    };
    raf.current = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf.current);
  }, [value, duration]);

  return <>{display}</>;
}
