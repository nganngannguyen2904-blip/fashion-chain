// Một kết nối STOMP dùng chung cho cả trang. Tự kết nối lại và đăng ký lại khi mất mạng.
// Dùng: FC.ws.subscribe('/topic/...', data => ...); FC.ws.send('/app/...', {...})
(function () {
    const subscriptions = [];
    const connectListeners = [];
    const client = new StompJs.Client({
        brokerURL: `${location.protocol === 'https:' ? 'wss' : 'ws'}://${location.host}/ws/websocket`,
        reconnectDelay: 2000
    });
    const listen = s => client.subscribe(s.destination, frame => s.callback(JSON.parse(frame.body)));

    client.onConnect = () => {
        subscriptions.forEach(listen);
        connectListeners.forEach(fn => {
            try { fn(); } catch (_) {}
        });
    };
    client.onStompError = frame => {
        console.warn('[WS STOMP ERROR]', frame?.headers?.message || frame);
    };

    window.FC = window.FC || {};
    FC.ws = {
        isConnected() {
            return Boolean(client.connected);
        },
        onConnect(callback) {
            if (typeof callback !== 'function') return;
            connectListeners.push(callback);
            if (client.connected) callback();
        },
        subscribe(destination, callback) {
            const s = { destination, callback };
            subscriptions.push(s);
            if (client.connected) listen(s);
        },
        send(destination, body) {
            if (!client.connected) return false;
            client.publish({ destination, body: JSON.stringify(body) });
            return true;
        }
    };
    client.activate();
})();
