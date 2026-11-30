import React from 'react';

interface UiToggleSwitchProps {
  checked: boolean;
  onChange: (checked: boolean) => void;
  ariaLabel?: string;
}

export const UiToggleSwitch: React.FC<UiToggleSwitchProps> = ({
  checked,
  onChange,
  ariaLabel,
}) => {
  return (
    <span className="relative inline-flex items-center shrink-0">
      <input
        type="checkbox"
        aria-label={ariaLabel}
        checked={checked}
        onChange={(e) => onChange(e.target.checked)}
        className="sr-only peer"
      />
      <span
        aria-hidden="true"
        data-checked={checked ? 'true' : 'false'}
        className="bf-switch-track peer-focus-visible:outline-2 peer-focus-visible:outline-[var(--ui-primary)] peer-focus-visible:outline-offset-2"
      >
        <span className="bf-switch-thumb" />
      </span>
    </span>
  );
};
