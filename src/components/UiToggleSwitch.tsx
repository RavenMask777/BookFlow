import React from 'react';

interface UiToggleSwitchProps {
  checked: boolean;
  onChange: (checked: boolean) => void;
  ariaLabel?: string;
  dataTestId?: string;
}

export const UiToggleSwitch: React.FC<UiToggleSwitchProps> = ({
  checked,
  onChange,
  ariaLabel,
  dataTestId,
}) => {
  return (
    <span className="relative inline-flex items-center justify-center w-11 h-8 shrink-0 cursor-pointer select-none">
      <input
        type="checkbox"
        data-testid={dataTestId}
        aria-label={ariaLabel}
        checked={checked}
        onChange={(e) => onChange(e.target.checked)}
        className="peer absolute inset-0 w-full h-full opacity-0 cursor-pointer z-10 m-0"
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
