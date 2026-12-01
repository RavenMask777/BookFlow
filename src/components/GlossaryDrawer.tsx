import React, { useEffect, useState } from 'react';
import { Plus, Replace, Trash2, X } from 'lucide-react';
import { GlossaryRule } from '../types/bookflow';
import { UiToggleSwitch } from './UiToggleSwitch';

interface GlossaryDrawerProps {
  bookId: string;
  initialFindText?: string;
  rules: GlossaryRule[];
  onSaveRule: (rule: GlossaryRule) => void;
  onDeleteRule: (id: string) => void;
  onClose: () => void;
}

export const GlossaryDrawer: React.FC<GlossaryDrawerProps> = ({
  bookId,
  initialFindText = '',
  rules,
  onSaveRule,
  onDeleteRule,
  onClose,
}) => {
  const [findText, setFindText] = useState(initialFindText);
  const [replaceText, setReplaceText] = useState('');
  const [matchCase, setMatchCase] = useState(false);
  const [wholeWord, setWholeWord] = useState(true);

  const handleAdd = (e: React.FormEvent) => {
    e.preventDefault();
    if (!findText.trim()) return;
    onSaveRule({
      id: `gloss_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
      bookId,
      findText: findText.trim(),
      replaceText: replaceText.trim() || findText.trim(),
      matchCase,
      wholeWord,
      enabled: true,
      createdAt: Date.now(),
    });
    setFindText('');
    setReplaceText('');
  };

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose]);

  return (
    <div
      className="fixed inset-0 z-50 flex justify-end bg-black/55 backdrop-blur-xs"
      onClick={onClose}
    >
      <aside
        role="dialog"
        aria-modal="true"
        aria-label="Term and name replacement glossary"
        data-testid="glossary-drawer"
        className="w-full max-w-md h-full bf-ui-surface border-l flex flex-col"
        style={{
          paddingTop: 'var(--bf-safe-top)',
          paddingBottom: 'var(--bf-safe-bottom)',
          paddingRight: 'var(--bf-safe-right)',
        }}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between px-5 py-4 border-b bf-ui-border">
          <div className="flex items-center gap-2.5">
            <Replace className="h-5 w-5 bf-ui-accent" />
            <div>
              <h2 className="text-sm font-semibold bf-ui-text">Term &amp; Name Replacement</h2>
              <p className="text-xs bf-ui-muted">
                Non-destructive live glossary across all chapters
              </p>
            </div>
          </div>
          <button
            type="button"
            aria-label="Close glossary drawer"
            onClick={onClose}
            className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl bf-ui-muted bf-ui-hover hover:bf-ui-text transition"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        {/* Add Rule Form */}
        <form onSubmit={handleAdd} className="p-4 border-b bf-ui-border bf-ui-card rounded-none space-y-3">
          <div className="grid grid-cols-1 gap-2.5">
            <div>
              <label htmlFor="glossary-find" className="text-xs bf-ui-muted block mb-1">
                Original Term / Name
              </label>
              <input
                id="glossary-find"
                type="text"
                value={findText}
                onChange={(e) => setFindText(e.target.value)}
                placeholder="e.g. Han Fei"
                className="w-full min-h-[42px] rounded-xl border bf-ui-input px-3 text-sm focus:outline-none"
              />
            </div>
            <div>
              <label htmlFor="glossary-replace" className="text-xs bf-ui-muted block mb-1">
                Display As (Replacement)
              </label>
              <input
                id="glossary-replace"
                type="text"
                value={replaceText}
                onChange={(e) => setReplaceText(e.target.value)}
                placeholder="e.g. Arthur Fei"
                className="w-full min-h-[42px] rounded-xl border bf-ui-input px-3 text-sm focus:outline-none"
              />
            </div>
          </div>

          <div className="flex items-center justify-between gap-2 pt-1">
            <div className="flex items-center gap-3 text-xs bf-ui-text">
              <div className="inline-flex items-center gap-2">
                <UiToggleSwitch
                  checked={wholeWord}
                  onChange={setWholeWord}
                  ariaLabel="Whole word"
                />
                <span>Whole word</span>
              </div>
              <div className="inline-flex items-center gap-2">
                <UiToggleSwitch
                  checked={matchCase}
                  onChange={setMatchCase}
                  ariaLabel="Match case"
                />
                <span>Match case</span>
              </div>
            </div>
            <button
              type="submit"
              disabled={!findText.trim()}
              className="min-h-[40px] inline-flex items-center gap-1.5 bf-ui-primary-btn px-4 text-xs font-semibold disabled:opacity-40 transition"
            >
              <Plus className="h-4 w-4" />
              Add Rule
            </button>
          </div>
        </form>

        {/* Active Rules List */}
        <div className="flex-1 overflow-y-auto divide-y bf-ui-border">
          {rules.length === 0 ? (
            <div className="p-8 text-center text-xs bf-ui-muted leading-relaxed">
              No replacement rules yet. Add character names or translated terms above to customize how they appear throughout this book.
            </div>
          ) : (
            rules.map((rule) => (
              <div
                key={rule.id}
                className="px-4 py-3 flex items-center justify-between gap-3 bf-ui-hover"
              >
                <div className="flex items-center gap-3 flex-1 min-w-0">
                  <UiToggleSwitch
                    checked={rule.enabled}
                    onChange={(enabled) => onSaveRule({ ...rule, enabled })}
                    ariaLabel={`Enable rule ${rule.findText}`}
                  />
                  <div className="min-w-0">
                    <div className="text-sm font-medium bf-ui-text truncate">
                      <span className="bf-ui-muted">{rule.findText}</span>
                      <span className="mx-2 bf-ui-accent">→</span>
                      <span>{rule.replaceText}</span>
                    </div>
                    <div className="text-[11px] bf-ui-muted">
                      {rule.wholeWord ? 'Whole word' : 'Substring'} ·{' '}
                      {rule.matchCase ? 'Case-sensitive' : 'Case-insensitive'}
                    </div>
                  </div>
                </div>
                <button
                  type="button"
                  aria-label={`Delete rule ${rule.findText}`}
                  onClick={() => onDeleteRule(rule.id)}
                  className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-lg bf-ui-muted hover:text-rose-400 transition"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            ))
          )}
        </div>
      </aside>
    </div>
  );
};
