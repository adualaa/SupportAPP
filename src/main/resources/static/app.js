const API = '/api/tickets';
let currentTicketId = null;

document.addEventListener('DOMContentLoaded', () => {
    loadTickets();
    document.getElementById('create-form').addEventListener('submit', onCreate);
    document.getElementById('refresh').addEventListener('click', loadTickets);
    document.getElementById('status-filter').addEventListener('change', loadTickets);
    document.getElementById('back').addEventListener('click', showList);
    document.getElementById('reply-form').addEventListener('submit', onReply);
    document.getElementById('resolve').addEventListener('click', () => changeStatus('resolve'));
    document.getElementById('close').addEventListener('click', () => changeStatus('close'));
});

async function onCreate(e) {
    e.preventDefault();
    const form = e.target;
    const subject = form.subject.value.trim();
    const customerName = form.customerName.value.trim();
    const customerContact = form.customerContact.value.trim();
    const firstMessage = form.firstMessage.value.trim();

    const res = await fetch(API, {
        method: 'POST',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({subject, customerName, customerContact})
    });
    const ticket = await res.json();
    if (firstMessage) {
        await fetch(`${API}/${ticket.id}/messages`, {
            method: 'POST',
            headers: {'Content-Type': 'application/json'},
            body: JSON.stringify({author: 'CUSTOMER', content: firstMessage})
        });
    }
    form.reset();
    loadTickets();
}

async function loadTickets() {
    const status = document.getElementById('status-filter').value;
    const url = status ? `${API}?status=${status}` : API;
    const res = await fetch(url);
    const tickets = await res.json();
    const list = document.getElementById('ticket-list');
    list.innerHTML = '';
    if (tickets.length === 0) {
        list.innerHTML = '<li class="empty">No tickets.</li>';
        return;
    }
    tickets.forEach(t => {
        const li = document.createElement('li');
        li.className = 'ticket';
        li.innerHTML = `
            <span class="badge ${t.status}">${t.status}</span>
            <strong>#${t.id}</strong> ${escapeHtml(t.subject)}
            <span class="muted">&mdash; ${escapeHtml(t.customerName)}</span>
        `;
        li.addEventListener('click', () => openTicket(t.id));
        list.appendChild(li);
    });
}

async function openTicket(id) {
    currentTicketId = id;
    document.getElementById('list-panel').classList.add('hidden');
    document.getElementById('detail-panel').classList.remove('hidden');
    const res = await fetch(`${API}/${id}`);
    const detail = await res.json();
    document.getElementById('detail-subject').textContent = `#${detail.id} ${detail.subject}`;
    document.getElementById('detail-meta').textContent =
        `${detail.status} · ${detail.customerName} · ${detail.customerContact}`;

    const msgList = document.getElementById('message-list');
    msgList.innerHTML = '';
    detail.messages.forEach(m => {
        const li = document.createElement('li');
        li.className = `message ${m.author.toLowerCase()}`;
        li.innerHTML = `<span class="author">${m.author}</span><span class="text">${escapeHtml(m.content)}</span>`;
        msgList.appendChild(li);
    });

    const sugList = document.getElementById('suggestion-list');
    sugList.innerHTML = '';
    if (detail.suggestions.length === 0) {
        sugList.innerHTML = '<li class="empty">No suggestions yet.</li>';
    } else {
        detail.suggestions.forEach(s => {
            const li = document.createElement('li');
            li.className = 'suggestion';
            li.innerHTML = `
                <div><strong>#${s.suggestedTicketId}</strong> &middot; score ${(s.score * 100).toFixed(0)}%</div>
                <div class="muted">${escapeHtml(s.summary || '')}</div>
                <div class="suggestion-actions">
                    <span class="badge ${s.decision}">${s.decision}</span>
                    ${s.decision === 'PENDING' ? `
                        <button data-id="${s.id}" data-decision="ACCEPTED">Accept</button>
                        <button data-id="${s.id}" data-decision="REJECTED">Reject</button>
                    ` : ''}
                </div>
            `;
            sugList.querySelectorAll('button[data-id]').forEach(btn => {
                btn.addEventListener('click', () => decideSuggestion(btn.dataset.id, btn.dataset.decision));
            });
            sugList.appendChild(li);
        });
    }
}

async function onReply(e) {
    e.preventDefault();
    const form = e.target;
    const content = form.content.value.trim();
    const author = form.author.value;
    if (!content) return;
    await fetch(`${API}/${currentTicketId}/messages`, {
        method: 'POST',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({author, content})
    });
    form.reset();
    openTicket(currentTicketId);
}

async function changeStatus(action) {
    await fetch(`${API}/${currentTicketId}/${action}`, {method: 'POST'});
    openTicket(currentTicketId);
}

async function decideSuggestion(suggestionId, decision) {
    await fetch(`${API}/${currentTicketId}/suggestions/${suggestionId}/decide`, {
        method: 'POST',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({decision})
    });
    openTicket(currentTicketId);
}

function showList() {
    document.getElementById('detail-panel').classList.add('hidden');
    document.getElementById('list-panel').classList.remove('hidden');
    currentTicketId = null;
}

function escapeHtml(s) {
    return String(s).replace(/[&<>"']/g, c => ({
        '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    }[c]));
}
