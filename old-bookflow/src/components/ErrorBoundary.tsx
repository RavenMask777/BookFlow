import React from 'react';
import { setNativeBarsVisibility } from '../utils/systemBars';
import { clearPendingBookOpen } from '../utils/readerFeatures';

interface ErrorBoundaryProps {
  children: React.ReactNode;
  resetKey?: string | number;
  contextLabel?: string;
  onReturnToLibrary?: () => void;
}

interface ErrorBoundaryState {
  hasError: boolean;
  errorMessage: string;
}

export class ErrorBoundary extends React.Component<ErrorBoundaryProps, ErrorBoundaryState> {
  constructor(props: ErrorBoundaryProps) {
    super(props);
    this.state = { hasError: false, errorMessage: '' };
  }

  static getDerivedStateFromError(error: Error): ErrorBoundaryState {
    return {
      hasError: true,
      errorMessage: error?.message || 'An unexpected rendering error occurred.',
    };
  }

  componentDidCatch(): void {
    clearPendingBookOpen();
    void setNativeBarsVisibility({ hideStatusBar: false, hideNavigationBar: false });
  }

  componentDidUpdate(prevProps: ErrorBoundaryProps): void {
    if (this.state.hasError && prevProps.resetKey !== this.props.resetKey) {
      this.setState({ hasError: false, errorMessage: '' });
    }
  }

  private handleReturnToLibrary = () => {
    clearPendingBookOpen();
    void setNativeBarsVisibility({ hideStatusBar: false, hideNavigationBar: false });
    this.setState({ hasError: false, errorMessage: '' });
    this.props.onReturnToLibrary?.();
  };

  private handleReload = () => {
    clearPendingBookOpen();
    window.location.reload();
  };

  render(): React.ReactNode {
    if (!this.state.hasError) {
      return this.props.children;
    }

    const { onReturnToLibrary, contextLabel } = this.props;

    return (
      <div
        role="alert"
        data-testid="app-error-boundary"
        className="min-h-screen bf-ui-bg bf-ui-text flex items-center justify-center px-6 py-10"
        style={{
          paddingTop: 'max(2.5rem, var(--bf-safe-top))',
          paddingBottom: 'max(2.5rem, var(--bf-safe-bottom))',
          paddingLeft: 'max(1.5rem, var(--bf-safe-left))',
          paddingRight: 'max(1.5rem, var(--bf-safe-right))',
        }}
      >
        <div className="w-full max-w-md rounded-2xl border bf-ui-surface bf-ui-border p-6 shadow-2xl space-y-4">
          <div className="space-y-1.5">
            <h1 className="text-lg font-semibold">
              {onReturnToLibrary ? 'Unable to open book' : 'Something went wrong'}
            </h1>
            <p className="text-sm bf-ui-muted leading-relaxed">
              {contextLabel
                ? `${contextLabel} encountered an issue while rendering.`
                : 'BookFlow hit an unexpected error while rendering this view.'}
            </p>
            {this.state.errorMessage && (
              <p className="rounded-xl border bf-ui-border px-3 py-2 text-xs bf-ui-muted break-words">
                {this.state.errorMessage}
              </p>
            )}
          </div>

          <div className="flex flex-wrap items-center gap-2.5 pt-1">
            {onReturnToLibrary && (
              <button
                type="button"
                onClick={this.handleReturnToLibrary}
                className="bf-ui-primary-btn min-h-[44px] px-4 rounded-xl text-sm font-semibold"
              >
                Return to Library
              </button>
            )}
            <button
              type="button"
              onClick={this.handleReload}
              className="bf-ui-secondary-btn min-h-[44px] px-4 rounded-xl text-sm font-medium border bf-ui-border"
            >
              Reload App
            </button>
          </div>
        </div>
      </div>
    );
  }
}
