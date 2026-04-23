import http from 'k6/http';
import ws from 'k6/ws';
import { check, sleep } from 'k6';

const BASE_URL    = __ENV.BASE_URL    || 'http://localhost:8080';
const BASE_URL_WS = __ENV.BASE_URL_WS || 'ws://localhost:8080/ws';

export const options = {
    scenarios: {
        // 1. SSE 연결 유지 테스트 (1000 VU, 30s)
        sse_connect: {
            executor: 'constant-vus',
            vus: 1000,
            duration: '30s',
            exec: 'sseConnect',
        },

        // 2. SSE 이벤트 발송 테스트 (200 VU, 20s)
        sse_event: {
            executor: 'constant-vus',
            vus: 200,
            duration: '20s',
            exec: 'sseEvent',
        },

        // 3. WebSocket 연결 유지력 테스트 (1000 VU, 30s)
        ws_connect: {
            executor: 'constant-vus',
            vus: 1000,
            duration: '30s',
            exec: 'wsConnect',
        },

        // 4. WebSocket 입찰 폭주 테스트 (500 VU, 20s)
        ws_burst: {
            executor: 'constant-vus',
            vus: 500,
            duration: '20s',
            exec: 'wsBurst',
        },
    },
};

// 1. SSE 연결 유지
export function sseConnect() {
    http.get(`${BASE_URL}/api/sse/connect/1`, {
        responseType: 'text',
    });
    sleep(30);
}

// 2. SSE 이벤트 발송
export function sseEvent() {
    http.get(`${BASE_URL}/api/sse/test-event`);
}

// 3. WebSocket 연결 유지력
export function wsConnect() {
    ws.connect(BASE_URL_WS, {}, function (socket) {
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

// 4. WebSocket 입찰 폭주
export function wsBurst() {
    ws.connect(BASE_URL_WS, {}, function (socket) {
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