let stompClient = null;
let stats = {
    total: 0,
    error: 0,
    warning: 0,
    info: 0
};

function connect() {
    const socket = new SockJS('http://localhost:8080/ws');
    stompClient = Stomp.over(socket);

    stompClient.connect({}, function (frame) {
        console.log('Connected: ' + frame);
        document.getElementById('connectionStatus').textContent = 'Connected ✓';
        document.getElementById('connectionStatus').className = 'connection-status connected';

        stompClient.subscribe('/topic/events', function (event) {
            const data = JSON.parse(event.body);
            displayEvent(data);
            updateStats(data.severity);
        });

        loadRecentEvents();
    }, function (error) {
        console.log('Connection error: ' + error);
        document.getElementById('connectionStatus').textContent = 'Disconnected ✗';
        document.getElementById('connectionStatus').className = 'connection-status disconnected';
        setTimeout(connect, 5000);
    });
}

function loadRecentEvents() {
    fetch('http://localhost:8080/api/events')
        .then(response => response.json())
        .then(events => {
            events.forEach(event => {
                displayEvent(event);
                updateStats(event.severity);
            })
        })
}

function sendEvent() {
    const event = {
        eventType: document.getElementById('eventType').value,
        source: document.getElementById('source').value,
        message: document.getElementById('message').value,
        severity: document.getElementById('severity').value,
    };

    fetch('http://localhost:8080/api/events', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json'
        },
        body: JSON.stringify(event)
    })
        .then(response => response.json())
        .then(event => console.log('Event sent:', event))
        .catch(error => console.error('Error sending event:', error));
}

function displayEvent(event) {
    const eventsDiv = document.getElementById('events');
    const eventDiv = document.createElement('div');
    eventDiv.className = `event ${event.severity}`;

    const timestamp = new Date(event.timestamp).toLocaleTimeString();

    eventDiv.innerHTML = `
            <div class="event-header">
                <div>
                    <span class="event-type">${event.eventType}</span>
                    <span class="event-severity severity-${event.severity}">${event.severity}</span>
                </div>
                <span class="event-time">${timestamp}</span>
            </div>
            <div><strong>Source:</strong> ${event.source}</div>
            <div><strong>Message:</strong> ${event.message}</div>
            <div><strong>ID:</strong> ${event.id}</div>
        `;
    eventsDiv.insertBefore(eventDiv, eventsDiv.firstChild);

    if (eventsDiv.childElementCount > 50) {
        eventsDiv.removeChild(eventsDiv.lastChild);
    }
}

function updateStats(severity) {
    stats.total++;
    if (severity === 'ERROR') {
        stats.error++;
    } else if (severity === 'WARNING') {
        stats.warning++;
    } else if (severity === 'INFO') {
        stats.info++;
    }
    updateCounters();
}

function clearEvents() {
    document.getElementById('events').innerHTML = '';
    stats = {total: 0, error: 0, warning: 0, info: 0};
    updateCounters();
}

function updateCounters() {
    document.getElementById('totalEvents').textContent = stats.total;
    document.getElementById('errorCount').textContent = stats.error;
    document.getElementById('warningCount').textContent = stats.warning;
    document.getElementById('infoCount').textContent = stats.info;
}

connect();

