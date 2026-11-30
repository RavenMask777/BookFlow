import React, { useEffect, useMemo, useState } from 'react';
import { BarChart3, BookOpen, Calendar, ChevronLeft, ChevronRight, Clock, X } from 'lucide-react';
import { BookRecord, BookStats } from '../types/bookflow';
import {
  buildAnnualReadingSummary,
  buildReadingCalendarMonth,
  CalendarDayCell,
} from '../utils/readerFeatures';

interface ReadingCalendarModalProps {
  books: BookRecord[];
  statsMap: Record<string, BookStats>;
  onOpenBook: (book: BookRecord) => void;
  onClose: () => void;
}

const MONTH_NAMES = [
  'January',
  'February',
  'March',
  'April',
  'May',
  'June',
  'July',
  'August',
  'September',
  'October',
  'November',
  'December',
];

const SHORT_MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
const WEEKDAYS = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];

function formatShortTime(seconds: number): string {
  if (seconds < 60) return `${seconds}s`;
  const mins = Math.round(seconds / 60);
  const hrs = Math.floor(mins / 60);
  const rem = mins % 60;
  return hrs > 0 ? `${hrs}h ${rem}m` : `${mins}m`;
}

export const ReadingCalendarModal: React.FC<ReadingCalendarModalProps> = ({
  books,
  statsMap,
  onOpenBook,
  onClose,
}) => {
  const now = new Date();
  const [viewMode, setViewMode] = useState<'calendar' | 'year'>('calendar');
  const [year, setYear] = useState(now.getFullYear());
  const [monthIndex, setMonthIndex] = useState(now.getMonth());
  const [selectedCell, setSelectedCell] = useState<CalendarDayCell | null>(null);

  const monthSummary = useMemo(
    () => buildReadingCalendarMonth(year, monthIndex, books, statsMap),
    [year, monthIndex, books, statsMap]
  );

  const annualSummary = useMemo(
    () => buildAnnualReadingSummary(year, statsMap),
    [year, statsMap]
  );

  const maxMonthlyMins = Math.max(1, ...annualSummary.monthMinutes);

  const stepMonth = (delta: -1 | 1) => {
    setSelectedCell(null);
    let nextMonth = monthIndex + delta;
    let nextYear = year;
    if (nextMonth < 0) {
      nextMonth = 11;
      nextYear -= 1;
    } else if (nextMonth > 11) {
      nextMonth = 0;
      nextYear += 1;
    }
    setYear(nextYear);
    setMonthIndex(nextMonth);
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
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 backdrop-blur-sm p-3 sm:p-5"
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label="Reading Calendar and Annual Statistics"
        data-testid="reading-calendar-modal"
        className="w-full max-w-xl rounded-2xl border bf-ui-surface overflow-hidden max-h-[90vh] flex flex-col"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header */}
        <div className="flex items-center justify-between gap-2 px-4 py-3 border-b bf-ui-border">
          <div className="flex items-center gap-2 min-w-0">
            <Calendar className="h-4 w-4 bf-ui-accent shrink-0" />
            <h2 className="text-sm font-semibold bf-ui-text whitespace-nowrap truncate">Reading Stats</h2>
          </div>
          <div className="flex items-center gap-1.5 shrink-0">
            <div className="flex rounded-xl bf-ui-input p-0.5 border">
              <button
                type="button"
                onClick={() => setViewMode('calendar')}
                className={`px-2.5 py-1 rounded-lg text-xs font-semibold transition whitespace-nowrap ${
                  viewMode === 'calendar' ? 'bf-ui-primary-btn' : 'bf-ui-muted hover:bf-ui-text'
                }`}
              >
                Calendar
              </button>
              <button
                type="button"
                onClick={() => setViewMode('year')}
                className={`px-2.5 py-1 rounded-lg text-xs font-semibold transition inline-flex items-center gap-1 whitespace-nowrap ${
                  viewMode === 'year' ? 'bf-ui-primary-btn' : 'bf-ui-muted hover:bf-ui-text'
                }`}
              >
                <BarChart3 className="h-3 w-3 shrink-0" />
                By Year
              </button>
            </div>
            <button
              type="button"
              aria-label="Close reading calendar"
              onClick={onClose}
              className="min-h-[38px] min-w-[38px] flex items-center justify-center rounded-xl bf-ui-muted bf-ui-hover hover:bf-ui-text"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
        </div>

        <div className="overflow-y-auto p-4 space-y-4">
          {viewMode === 'calendar' ? (
            <>
              {/* Month Switcher + Monthly Summary Pills */}
              <div className="flex items-center justify-between">
                <button
                  type="button"
                  aria-label="Previous month"
                  onClick={() => stepMonth(-1)}
                  className="min-h-[38px] min-w-[38px] rounded-xl bf-ui-option border flex items-center justify-center transition"
                >
                  <ChevronLeft className="h-4 w-4" />
                </button>
                <div className="text-center">
                  <div className="text-sm font-bold bf-ui-text">
                    {MONTH_NAMES[monthIndex]} {year}
                  </div>
                  <div className="text-[11px] bf-ui-muted tabular-nums">
                    {monthSummary.activeDaysCount} {monthSummary.activeDaysCount === 1 ? 'day' : 'days'} ·{' '}
                    {formatShortTime(monthSummary.totalSecondsInMonth)} read ·{' '}
                    {monthSummary.booksTouchedCount} {monthSummary.booksTouchedCount === 1 ? 'book' : 'books'}
                  </div>
                </div>
                <button
                  type="button"
                  aria-label="Next month"
                  onClick={() => stepMonth(1)}
                  className="min-h-[38px] min-w-[38px] rounded-xl bf-ui-option border flex items-center justify-center transition"
                >
                  <ChevronRight className="h-4 w-4" />
                </button>
              </div>

              {/* Weekday Headers */}
              <div className="grid grid-cols-7 gap-1.5 text-center text-[11px] font-semibold bf-ui-muted">
                {WEEKDAYS.map((day) => (
                  <div key={day} className="py-1">
                    {day}
                  </div>
                ))}
              </div>

              {/* Calendar Grid with Book Cover Thumbnails Inside Day Cells */}
              <div className="grid grid-cols-7 gap-1.5">
                {monthSummary.cells.map((cell) => {
                  const isToday =
                    cell.dateKey ===
                    `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(
                      now.getDate()
                    ).padStart(2, '0')}`;
                  const topEntry = cell.entries[0];
                  const isSelected = selectedCell?.dateKey === cell.dateKey;

                  return (
                    <button
                      key={cell.dateKey}
                      type="button"
                      onClick={() => setSelectedCell(cell)}
                      data-testid={`calendar-day-${cell.dateKey}`}
                      className={`relative min-h-[68px] rounded-xl border p-1 flex flex-col justify-between text-left transition overflow-hidden ${
                        !cell.isCurrentMonth
                          ? 'opacity-35 bf-ui-option'
                          : isSelected
                            ? 'bf-ui-option-active'
                            : isToday
                              ? 'bf-ui-card border'
                              : 'bf-ui-option'
                      }`}
                      style={
                        isToday && !isSelected
                          ? { borderColor: 'var(--ui-primary-border)' }
                          : undefined
                      }
                    >
                      <div className="flex items-center justify-between w-full z-10">
                        <span
                          className={`text-[10px] font-semibold tabular-nums ${
                            isToday ? 'bf-ui-accent' : 'bf-ui-text'
                          }`}
                        >
                          {cell.dayOfMonth}
                        </span>
                        {cell.entries.length > 1 && (
                          <span className="text-[9px] font-bold px-1 rounded bf-ui-option-active bf-ui-accent">
                            +{cell.entries.length - 1}
                          </span>
                        )}
                      </div>

                      {topEntry ? (
                        <div className="mt-1 w-full h-9 rounded-md overflow-hidden border bf-ui-border bf-ui-input relative">
                          {topEntry.book.coverUrl ? (
                            <img
                              src={topEntry.book.coverUrl}
                              alt={topEntry.book.title}
                              referrerPolicy="no-referrer"
                              className="w-full h-full object-cover"
                            />
                          ) : (
                            <div className="w-full h-full flex items-center justify-center">
                              <BookOpen className="h-3.5 w-3.5 bf-ui-muted" />
                            </div>
                          )}
                        </div>
                      ) : (
                        <div className="h-9" />
                      )}
                    </button>
                  );
                })}
              </div>

              {/* Selected Day Breakdown */}
              {selectedCell && (
                <div className="rounded-xl border bf-ui-card p-3 space-y-2">
                  <div className="flex items-center justify-between text-xs">
                    <span className="font-semibold bf-ui-text">{selectedCell.dateKey}</span>
                    <span className="bf-ui-muted tabular-nums">
                      {selectedCell.entries.length > 0
                        ? `${formatShortTime(selectedCell.totalSeconds)} total`
                        : 'No reading logged'}
                    </span>
                  </div>
                  {selectedCell.entries.map((entry) => (
                    <button
                      key={entry.book.id}
                      type="button"
                      onClick={() => {
                        onClose();
                        onOpenBook(entry.book);
                      }}
                      className="w-full flex items-center justify-between gap-3 rounded-lg bf-ui-input border bf-ui-hover p-2 text-left transition"
                    >
                      <div className="flex items-center gap-2.5 min-w-0">
                        {entry.book.coverUrl ? (
                          <img
                            src={entry.book.coverUrl}
                            alt={entry.book.title}
                            referrerPolicy="no-referrer"
                            className="h-9 w-7 rounded object-cover shrink-0"
                          />
                        ) : (
                          <div className="h-9 w-7 rounded bf-ui-card flex items-center justify-center shrink-0">
                            <BookOpen className="h-3.5 w-3.5 bf-ui-muted" />
                          </div>
                        )}
                        <div className="min-w-0">
                          <div className="text-xs font-semibold bf-ui-text truncate">
                            {entry.book.title}
                          </div>
                          <div className="text-[11px] bf-ui-muted truncate">{entry.book.author}</div>
                        </div>
                      </div>
                      <span className="text-xs font-mono bf-ui-accent shrink-0 tabular-nums">
                        {formatShortTime(entry.seconds)}
                      </span>
                    </button>
                  ))}
                </div>
              )}
            </>
          ) : (
            /* Annual Reading Chart ("Statistics By Year") */
            <div className="space-y-4">
              <div className="flex items-center justify-between">
                <button
                  type="button"
                  aria-label="Previous year"
                  onClick={() => setYear((y) => y - 1)}
                  className="min-h-[38px] min-w-[38px] rounded-xl bf-ui-option border flex items-center justify-center transition"
                >
                  <ChevronLeft className="h-4 w-4" />
                </button>
                <div className="text-center">
                  <div className="text-sm font-bold bf-ui-text">{year} Reading Overview</div>
                  <div className="text-[11px] bf-ui-muted inline-flex items-center gap-1 tabular-nums">
                    <Clock className="h-3 w-3 bf-ui-accent" />
                    {annualSummary.totalMinutes} minutes logged in {year}
                  </div>
                </div>
                <button
                  type="button"
                  aria-label="Next year"
                  onClick={() => setYear((y) => y + 1)}
                  className="min-h-[38px] min-w-[38px] rounded-xl bf-ui-option border flex items-center justify-center transition"
                >
                  <ChevronRight className="h-4 w-4" />
                </button>
              </div>

              <div className="rounded-2xl border bf-ui-card p-4">
                <div className="h-44 flex items-end justify-between gap-2">
                  {annualSummary.monthMinutes.map((mins, idx) => {
                    const heightPct = mins > 0 ? Math.max(8, Math.round((mins / maxMonthlyMins) * 100)) : 3;
                    return (
                      <button
                        key={SHORT_MONTHS[idx]}
                        type="button"
                        onClick={() => {
                          setMonthIndex(idx);
                          setViewMode('calendar');
                        }}
                        className="flex-1 flex flex-col items-center gap-1.5 group h-full justify-end"
                        title={`${SHORT_MONTHS[idx]}: ${mins} min`}
                      >
                        <span className="text-[9px] bf-ui-muted tabular-nums opacity-0 group-hover:opacity-100 transition">
                          {mins}m
                        </span>
                        <div
                          className={`w-full rounded-t-md transition-all ${
                            mins > 0 ? 'bf-ui-accent-bg' : 'bf-ui-input border'
                          }`}
                          style={{ height: `${heightPct}%` }}
                        />
                        <span className="text-[10px] bf-ui-muted font-medium">{SHORT_MONTHS[idx]}</span>
                      </button>
                    );
                  })}
                </div>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
