import './bootstrap.js';
import './styles/app.css';
import * as Turbo from '@hotwired/turbo';
import "@hotwired/turbo";

Turbo.start();

// ✅ This tells Turbo to accept stream responses on forms with data-turbo-stream
document.addEventListener('turbo:submit-start', function(e) {
  e.detail.fetchOptions.headers['Accept'] = 'text/vnd.turbo-stream.html, text/html, application/xhtml+xml';
});

window.Turbo.session.drive = false;