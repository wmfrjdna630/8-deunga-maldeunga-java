import http from 'k6/http';
import { sleep } from 'k6';

// SSE 시나리오: 연결 유지 → 이벤트 발송 순차 실행
export const options = {
    scenarios: {
        sse_connect: {
            executor: 'constant-vus',
            vus: 1000,
            duration: '30s',
            startTime: '0s',
            exec: 'sseConnect',
        },
        sse_event: {
            executor: 'constant-vus',
            vus: 200,
            duration: '20s',
            startTime: '35s', // sse_connect 끝나고 5초 후 시작
            exec: 'sseEvent',
        },
    },
};

// SSE 연결 유지 테스트
export function sseConnect() {
    const url = `${__ENV.BASE_URL || 'http://localhost:8080'}/api/sse/connect/1`;

    http.get(url, {
        responseType: 'text',
    });

    sleep(30);
}

// SSE 이벤트 발송 테스트
export function sseEvent() {
    const url = `${__ENV.BASE_URL || 'http://localhost:8080'}/api/sse/test-event`;

    http.get(url);
}
