import { useEffect, useState } from 'react';

export function useCountdown(expiresAtIso) {
  const calculateRemaining = () => {
    if (!expiresAtIso) return 0;
    const diffMs = new Date(expiresAtIso).getTime() - Date.now();
    return Math.max(0, Math.floor(diffMs / 1000));
  };

  const [secondsLeft, setSecondsLeft] = useState(calculateRemaining);

  useEffect(() => {
    setSecondsLeft(calculateRemaining());
    if (!expiresAtIso) return;

    const timer = setInterval(() => {
      const next = calculateRemaining();
      setSecondsLeft(next);
      if (next <= 0) clearInterval(timer);
    }, 1000);

    return () => clearInterval(timer);
  }, [expiresAtIso]);

  const minutes = String(Math.floor(secondsLeft / 60)).padStart(2, '0');
  const seconds = String(secondsLeft % 60).padStart(2, '0');

  return {
    secondsLeft,
    formatted: `${minutes}:${seconds}`,
    isExpired: secondsLeft <= 0,
  };
}
