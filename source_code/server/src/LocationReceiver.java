package server.src;

import java.io.BufferedReader;
import java.io.FileWriter;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.LocalDateTime;

/*
 * Simple TCP location receiver corresponding to the book's Location Receiver
 * example (port 9091). This is separate from the HTTP API used by MainActivity.
 *
 * A client can send one line such as: 12.9716,77.5946
 */
public class LocationReceiver {
    public static void main(String[] args) throws Exception {
        final int port = 9091;
        final String outputFile = "Location.txt";

        try (ServerSocket listener = new ServerSocket(port)) {
            System.out.println("Location Receiver listening on port " + port);

            while (true) {
                try (Socket socket = listener.accept();
                     BufferedReader input = new BufferedReader(
                             new InputStreamReader(socket.getInputStream()));
                     FileWriter file = new FileWriter(outputFile, true)) {

                    socket.setKeepAlive(true);
                    String location = input.readLine();

                    if (location != null && !location.trim().isEmpty()) {
                        String record = LocalDateTime.now() + " | " + location.trim();
                        file.write(record + System.lineSeparator());
                        file.flush();

                        socket.getOutputStream().write(
                                ("Location received: " + location.trim() + "\n").getBytes()
                        );
                        socket.getOutputStream().flush();
                        System.out.println(record);
                    }
                } catch (Exception clientError) {
                    System.err.println("Client error: " + clientError.getMessage());
                }
            }
        }
    }
}
