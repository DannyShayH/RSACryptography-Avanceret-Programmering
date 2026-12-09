package messenger;

import java.io.IOException;

public class Main {
    static void main() {

        MessengerServer server = new MessengerServer();

        try {
            server.start();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
