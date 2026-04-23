import http from 'k6/http';

export const options = {
    vus: 200,
    duration: '20s',
};

export default function () {

    const url = `${__ENV.BASE_URL || 'http://localhost:8080'}/api/sse/test-event`;

    http.get(url);
}