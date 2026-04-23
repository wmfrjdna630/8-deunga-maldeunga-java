
import ws from 'k6/ws';

//입찰 폭주 테스트
export const options = {
    vus: 500,
    duration: '20s',
};

export default function () {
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