
import http from 'k6/http';
import { sleep } from 'k6';

export const options = {
    vus: 1000,
    duration: '30s',
};

export default function () {

    const url = `${__ENV.BASE_URL || 'http://localhost:8080'}/api/sse/connect/1`;

    http.get(url, {
        responseType: 'text',
    });

    sleep(30);
}