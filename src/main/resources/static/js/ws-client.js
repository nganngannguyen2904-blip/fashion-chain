// Một kết nối STOMP dùng chung cho cả trang. Tự kết nối lại và đăng ký lại khi mất mạng.
// Dùng: FC.ws.subscribe('/topic/...', data => ...); FC.ws.send('/app/...', {...})
(function () {
    const subscriptions = [];
    const client = new StompJs.Client({
        brokerURL: `${location.protocol === 'https:' ? 'wss' : 'ws'}://${location.host}/ws/websocket`,
        reconnectDelay: 5000
    });
    const listen = s => client.subscribe(s.destination, frame => s.callback(JSON.parse(frame.body)));

    client.onConnect = () => subscriptions.forEach(listen);

    window.FC = window.FC || {};
    FC.ws = {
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
