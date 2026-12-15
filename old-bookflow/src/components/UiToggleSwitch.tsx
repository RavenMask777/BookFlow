import React from 'react';

interface UiToggleSwitchProps {
  checked: boolean;
  onChange: (checked: boolean) => void;
  ariaLabel?: string;
  dataTestId?: string;
  disabled?: boolean;
}

export const UiToggleSwitch: React.FC<UiToggleSwitchProps> = ({
  checked,
  onChange,
  ariaLabel,
  dataTestId,
  disabled = false,
}) => {
  return (
    <span
      className={`relative inline-flex items-center justify-center w-11 h-8 shrink-0 select-none ${
        disabled ? 'cursor-not-allowed' : 'cursor-pointer'
      }`}
    >
      <input
        type="checkbox"
        data-testid={dataTestId}
        aria-label={ariaLabel}
        checked={checked}
        disabled={disabled}
        onChange={(e) => {
          if (disabled) return;
          onChange(e.target.checked);
        }}
        className={`peer absolute inset-0 w-full h-full opacity-0 z-10 m-0 ${
          disabled ? 'cursor-not-allowed' : 'cursor-pointer'
        }`}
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
