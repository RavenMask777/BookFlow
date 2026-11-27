import React, { useState } from 'react';
import { Plus, Replace, Trash2, X } from 'lucide-react';
import { GlossaryRule } from '../types/bookflow';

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
        className="w-full max-w-md h-full bg-[#12151D] text-slate-100 border-l border-slate-800 flex flex-col shadow-2xl"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between px-5 py-4 border-b border-slate-800">
          <div className="flex items-center gap-2.5">
            <Replace className="h-5 w-5 text-sky-400" />
            <div>
              <h2 className="text-sm font-semibold">Term &amp; Name Replacement</h2>
              <p className="text-xs text-slate-400">
                Non-destructive live glossary across all chapters
              </p>
            </div>
          </div>
          <button
            type="button"
            aria-label="Close glossary drawer"
            onClick={onClose}
            className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl text-slate-400 hover:bg-slate-800 hover:text-white transition"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        {/* Add Rule Form */}
        <form onSubmit={handleAdd} className="p-4 border-b border-slate-800 space-y-3 bg-[#0E1117]">
          <div className="grid grid-cols-1 gap-2.5">
            <div>
              <label htmlFor="glossary-find" className="text-xs text-slate-400 block mb-1">
                Original Term / Name
              </label>
              <input
                id="glossary-find"
                type="text"
                value={findText}
                onChange={(e) => setFindText(e.target.value)}
                placeholder="e.g. Han Fei"
                className="w-full min-h-[42px] rounded-xl border border-slate-700 bg-[#171B24] px-3 text-sm text-slate-100 focus:outline-none focus:border-sky-400"
              />
            </div>
            <div>
              <label htmlFor="glossary-replace" className="text-xs text-slate-400 block mb-1">
                Display As (Replacement)
              </label>
              <input
                id="glossary-replace"
                type="text"
                value={replaceText}
                onChange={(e) => setReplaceText(e.target.value)}
                placeholder="e.g. Arthur Fei"
                className="w-full min-h-[42px] rounded-xl border border-slate-700 bg-[#171B24] px-3 text-sm text-slate-100 focus:outline-none focus:border-sky-400"
              />
            </div>
          </div>

          <div className="flex items-center justify-between gap-2 pt-1">
            <div className="flex items-center gap-4 text-xs text-slate-300">
              <label className="inline-flex items-center gap-1.5 cursor-pointer">
                <input
                  type="checkbox"
                  checked={wholeWord}
                  onChange={(e) => setWholeWord(e.target.checked)}
                  className="h-4 w-4 accent-sky-400"
                />
                Whole word
              </label>
              <label className="inline-flex items-center gap-1.5 cursor-pointer">
                <input
                  type="checkbox"
                  checked={matchCase}
                  onChange={(e) => setMatchCase(e.target.checked)}
                  className="h-4 w-4 accent-sky-400"
                />
                Match case
              </label>
            </div>
            <button
              type="submit"
              disabled={!findText.trim()}
              className="min-h-[40px] inline-flex items-center gap-1.5 rounded-xl bg-sky-500 px-4 text-xs font-semibold text-slate-950 hover:bg-sky-400 disabled:opacity-40 transition"
            >
              <Plus className="h-4 w-4" />
              Add Rule
            </button>
          </div>
        </form>

        {/* Active Rules List */}
        <div className="flex-1 overflow-y-auto divide-y divide-slate-800/70">
          {rules.length === 0 ? (
            <div className="p-8 text-center text-xs text-slate-400 leading-relaxed">
              No replacement rules yet. Add character names or translated terms above to customize how they appear throughout this book.
            </div>
          ) : (
            rules.map((rule) => (
              <div
                key={rule.id}
                className="px-4 py-3 flex items-center justify-between gap-3 hover:bg-slate-800/35"
              >
                <label className="flex items-center gap-3 flex-1 min-w-0 cursor-pointer">
                  <input
                    type="checkbox"
                    checked={rule.enabled}
                    onChange={(e) => onSaveRule({ ...rule, enabled: e.target.checked })}
                    className="h-4 w-4 accent-sky-400 shrink-0"
                  />
                  <div className="min-w-0">
                    <div className="text-sm font-medium text-slate-100 truncate">
                      <span className="text-slate-400">{rule.findText}</span>
                      <span className="mx-2 text-sky-400">→</span>
                      <span>{rule.replaceText}</span>
                    </div>
                    <div className="text-[11px] text-slate-500">
                      {rule.wholeWord ? 'Whole word' : 'Substring'} ·{' '}
                      {rule.matchCase ? 'Case-sensitive' : 'Case-insensitive'}
                    </div>
                  </div>
                </label>
                <button
                  type="button"
                  aria-label={`Delete rule ${rule.findText}`}
                  onClick={() => onDeleteRule(rule.id)}
                  className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-lg text-slate-500 hover:text-rose-400 transition"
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
