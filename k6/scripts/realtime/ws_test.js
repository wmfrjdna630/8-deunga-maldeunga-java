import ws from 'k6/ws';
import { check } from 'k6';

// WS 시나리오: 연결 유지 → 입찰 폭주 순차 실행
export const options = {
    scenarios: {
        ws_connect: {
            executor: 'constant-vus',
            vus: 1000,
            duration: '30s',
            startTime: '0s',
            exec: 'wsConnect',
        },
        ws_burst: {
            executor: 'constant-vus',
            vus: 500,
            duration: '20s',
            startTime: '35s', // ws_connect 끝나고 5초 후 시작
            exec: 'wsBurst',
        },
    },
};

// 10k 연결 유지력 테스트
export function wsConnect() {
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

// 입찰 폭주 테스트
export function wsBurst() {
    const url = `${__ENV.BASE_URL_WS || 'ws://localhost:8080/ws'}`;

    ws.connect(url, {}, function (socket) {
        socket.on('open', () => {
            let count = 0;

            const interval = setInterval(() => {
                socket.send(JSON.stringify({
                    type: "BID",
                    auctionId: 1,
                    price: 1000 + count++
                }));
            }, 100);

            socket.setTimeout(() => {
                clearInterval(interval);
                socket.close();
            }, 10000);
        });
    });
}
