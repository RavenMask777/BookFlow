import test from 'node:test';
import assert from 'node:assert/strict';
import {
  EMPTY_BOOK_DESCRIPTION,
  formatBookDescription,
  splitDescriptionParagraphs,
} from './bookDescription';

test('formatBookDescription strips XML-escaped HTML markup into clean multi-paragraph text', () => {
  const raw = `&lt;div&gt;&lt;p&gt;First &lt;strong&gt;bold&lt;/strong&gt; insight about&nbsp;&amp; beyond.&lt;/p&gt;&lt;p&gt;Second line&lt;br/&gt;continues &amp;ldquo;cleanly&amp;rdquo;.&lt;/p&gt;&lt;/div&gt;`;
  const formatted = formatBookDescription(raw);
  assert.equal(formatted.includes('<p>'), false);
  assert.equal(formatted.includes('&lt;'), false);
  assert.equal(formatted.includes('First bold insight about & beyond.'), true);
  assert.equal(formatted.includes('Second line\ncontinues “cleanly”.'), true);

  const paras = splitDescriptionParagraphs(formatted);
  assert.equal(paras.length, 2);
});

test('formatBookDescription strips script/style contents safely and formats list items', () => {
  const raw = `<script>alert("xss")</script><style>.x{color:red}</style><p>Summary:</p><ul><li>Alpha</li><li>Beta</li></ul>`;
  const formatted = formatBookDescription(raw);
  assert.equal(formatted.includes('alert'), false);
  assert.equal(formatted.includes('color:red'), false);
  assert.equal(formatted.includes('• Alpha'), true);
  assert.equal(formatted.includes('• Beta'), true);
});

test('formatBookDescription preserves literal angle brackets in math expressions and handles empty fallback', () => {
  const math = formatBookDescription('Since 3 < 5 and 9 > 4, accuracy improves.');
  assert.equal(math, 'Since 3 < 5 and 9 > 4, accuracy improves.');

  assert.equal(formatBookDescription('   <p><br/></p>  '), '');
  assert.deepEqual(splitDescriptionParagraphs(''), []);
  assert.equal(EMPTY_BOOK_DESCRIPTION, 'No description available');
});
