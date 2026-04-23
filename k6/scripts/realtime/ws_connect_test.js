import ws from 'k6/ws';
import { check } from 'k6';

//10k 연결 유지력 테스트
//
export const options = {
    vus: 1000,
    duration: '30s',
};

export default function () {
    const url = `${__ENV.BASE_URL_WS || 'ws://localhost:8080/ws'}`;

    ws.connect(url, {}, function (socket) {

        socket.on('open', () => {
            socket.send('subscribe');
        });

        socket.on('message', (msg) => {
            // latency 측정 가능
        });

        socket.setTimeout(() => {
            socket.close();
        }, 30000);
    });
}