let currentQuery = '';
let currentPage = 1;
let totalResults = 0;
let debounceTimer = null;

function goHome() {
  currentQuery = '';
  currentPage = 1;
  document.getElementById('searchInput').value = '';
  document.getElementById('results').innerHTML = '';
  document.getElementById('pagination').innerHTML = '';
  document.getElementById('statistics').textContent = '';
  document.getElementById('searchInput').focus();
}

function search(page) {
  const input = document.getElementById('searchInput');
  const query = input.value.trim();
  if (!query) return;

  currentQuery = query;
  currentPage = page || 1;

  const resultsDiv = document.getElementById('results');
  resultsDiv.innerHTML = '<div class="spinner"></div>';

  document.getElementById('suggestions').classList.remove('show');

  if (!page || page === 1) {
    if (history.state && history.state.search) {
      history.replaceState({ search: true }, '');
    } else {
      history.pushState({ search: true }, '');
    }
  }

  fetch(`/api/search?q=${encodeURIComponent(query)}&page=${currentPage}&limit=10`)
    .then(r => r.json())
    .then(data => {
      renderResults(data);
    })
    .catch(err => {
      resultsDiv.innerHTML = '<div class="no-results"><span class="icon">⚠</span>Error connecting to server</div>';
    });
}

function renderResults(data) {
  const resultsDiv = document.getElementById('results');
  const paginationDiv = document.getElementById('pagination');
  const statsDiv = document.getElementById('statistics');

  if (data.total > 0) {
    statsDiv.textContent = `About ${data.total.toLocaleString()} results (${data.searchTime.toFixed(2)} seconds)`;
  } else {
    statsDiv.textContent = '';
  }

  if (!data.results || data.results.length === 0) {
    resultsDiv.innerHTML = `<div class="no-results">
      <span class="icon">🔍</span>
      No results found for "<strong>${escapeHtml(currentQuery)}</strong>"
      <div style="font-size:13px;margin-top:8px;color:#999">Try different keywords</div>
    </div>`;
    paginationDiv.innerHTML = '';
    return;
  }

  let html = '';
  data.results.forEach(r => {
    const desc = highlightTerms(r.snippet || r.description || '', currentQuery);
    const displayUrl = r.displayUrl || r.url || '';
    html += `
      <div class="result-item">
        <a class="title" href="${escapeHtml(r.url)}" onclick="openViewer(event, '${escapeHtml(r.url)}')">${escapeHtml(r.title)}</a>
        <div class="display-url">${escapeHtml(displayUrl)}</div>
        <div class="description">${desc}</div>
        <div class="score">Score: ${r.score.toFixed(4)}</div>
      </div>
    `;
  });
  resultsDiv.innerHTML = html;

  const totalPages = Math.ceil(data.total / 10);
  if (totalPages > 1) {
    let phtml = '';
    const start = Math.max(1, currentPage - 4);
    const end = Math.min(totalPages, start + 9);
    for (let i = start; i <= end; i++) {
      phtml += `<button class="${i === currentPage ? 'active' : ''}" onclick="search(${i})">${i}</button>`;
    }
    paginationDiv.innerHTML = phtml;
  } else {
    paginationDiv.innerHTML = '';
  }
}

function highlightTerms(text, query) {
  if (!text || !query) return escapeHtml(text || '');
  const terms = query.toLowerCase().split(/\s+/).filter(t => t.length > 1);
  let result = escapeHtml(text);
  terms.forEach(term => {
    const regex = new RegExp(`(${term})`, 'gi');
    result = result.replace(regex, '<mark>$1</mark>');
  });
  return result;
}

function escapeHtml(text) {
  const div = document.createElement('div');
  div.textContent = text;
  return div.innerHTML;
}

document.getElementById('searchInput').addEventListener('keydown', e => {
  if (e.key === 'Enter') search(1);
});

document.getElementById('searchInput').addEventListener('input', e => {
  clearTimeout(debounceTimer);
  const val = e.target.value.trim();
  if (val.length < 2) {
    document.getElementById('suggestions').classList.remove('show');
    return;
  }
  debounceTimer = setTimeout(() => {
    fetch(`/api/suggest?q=${encodeURIComponent(val)}`)
      .then(r => r.json())
      .then(data => {
        const box = document.getElementById('suggestions');
        if (data.suggestions && data.suggestions.length > 0) {
          box.innerHTML = data.suggestions.map(s =>
            `<div onclick="selectSuggestion('${escapeHtml(s)}')">${escapeHtml(s)}</div>`
          ).join('');
          box.classList.add('show');
        } else {
          box.classList.remove('show');
        }
      });
  }, 200);
});

function selectSuggestion(text) {
  document.getElementById('searchInput').value = text;
  document.getElementById('suggestions').classList.remove('show');
  search(1);
}

document.addEventListener('click', e => {
  if (!e.target.closest('.search-bar')) {
    document.getElementById('suggestions').classList.remove('show');
  }
});

let currentViewerUrl = '';

function openViewer(e, url) {
  e.preventDefault();
  currentViewerUrl = url;
  document.getElementById('viewerUrl').textContent = url;
  document.getElementById('viewerFrame').src = url;
  document.getElementById('viewerOverlay').classList.add('open');
  document.body.style.overflow = 'hidden';
  history.pushState({ viewer: true }, '');
}

function openOriginal() {
  window.open(currentViewerUrl, '_blank');
}

function closeViewer(e) {
  if (e && e.target !== document.getElementById('viewerOverlay')) return;
  document.getElementById('viewerOverlay').classList.remove('open');
  document.getElementById('viewerFrame').src = '';
  document.body.style.overflow = '';
}

window.addEventListener('popstate', e => {
  if (document.getElementById('viewerOverlay').classList.contains('open')) {
    closeViewer();
    return;
  }
  goHome();
});

document.querySelectorAll('.nav-links a').forEach(a => {
  a.addEventListener('click', e => {
    e.preventDefault();
    document.querySelectorAll('.nav-links a').forEach(l => l.classList.remove('active'));
    a.classList.add('active');
  });
});

fetch('/api/stats').then(r => r.json()).then(stats => {
  const s = document.getElementById('statistics');
  if (stats.pagesCrawled > 0) {
    s.textContent = `${stats.pagesCrawled} pages crawled | ${stats.termsIndexed} terms indexed`;
  }
}).catch(() => {});
