package api;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Random;
import java.util.function.Consumer;

public class LaundryWsClient {
    private final String host;
    private final int port;
    private final Consumer<String> onMessage;
    private volatile boolean running = true;

    public LaundryWsClient(String host, int port, Runnable onMessage) {
        this(host, port, raw -> {
            if (onMessage != null) {
                onMessage.run();
            }
        });
    }

    public LaundryWsClient(String host, int port, Consumer<String> onMessage) {
        this.host = host;
        this.port = port;
        this.onMessage = onMessage;
    }

    public void start() {
        Thread t = new Thread(() -> {
            while (running) {
                try (Socket socket = new Socket(host, port)) {
                    byte[] nonce = new byte[16];
                    new Random().nextBytes(nonce);
                    String key = Base64.getEncoder().encodeToString(nonce);

                    OutputStream out = socket.getOutputStream();
                    String req = "GET / HTTP/1.1\r\n"
                            + "Host: " + host + ":" + port + "\r\n"
                            + "Upgrade: websocket\r\n"
                            + "Connection: Upgrade\r\n"
                            + "Sec-WebSocket-Key: " + key + "\r\n"
                            + "Sec-WebSocket-Version: 13\r\n\r\n";
                    out.write(req.getBytes(StandardCharsets.UTF_8));
                    out.flush();

                    InputStream in = socket.getInputStream();
                    StringBuilder hs = new StringBuilder();
                    int prev = -1, cur;
                    while ((cur = in.read()) != -1) {
                        hs.append((char) cur);
                        if (prev == '\r' && cur == '\n' && hs.toString().endsWith("\r\n\r\n")) {
                            break;
                        }
                        prev = cur;
                    }

                    if (!hs.toString().contains("101")) {
                        Thread.sleep(2000);
                        continue;
                    }

                    while (running) {
                        int b1 = in.read();
                        int b2 = in.read();
                        if (b1 == -1 || b2 == -1) break;

                        boolean masked = (b2 & 0x80) != 0;
                        long len = b2 & 0x7F;
                        if (len == 126) {
                            len = ((in.read() & 0xFF) << 8) | (in.read() & 0xFF);
                        } else if (len == 127) {
                            len = 0;
                            for (int i = 0; i < 8; i++) {
                                len = (len << 8) | (in.read() & 0xFF);
                            }
                        }

                        byte[] mask = new byte[4];
                        if (masked) {
                            in.readNBytes(mask, 0, 4);
                        }

                        byte[] payload = in.readNBytes((int) len);
                        if (masked) {
                            for (int i = 0; i < payload.length; i++) {
                                payload[i] ^= mask[i % 4];
                            }
                        }

                        int opcode = b1 & 0x0F;
                        if (opcode == 0x08) break;
                        if (opcode == 0x09) {
                            // Balas PING dengan PONG (masked sesuai RFC 6455)
                            byte[] pongMask = new byte[4];
                            new Random().nextBytes(pongMask);
                            byte[] pongFrame = new byte[6 + payload.length];
                            pongFrame[0] = (byte) 0x8A;
                            pongFrame[1] = (byte) (0x80 | payload.length);
                            System.arraycopy(pongMask, 0, pongFrame, 2, 4);
                            for (int i = 0; i < payload.length; i++) {
                                pongFrame[6 + i] = (byte) (payload[i] ^ pongMask[i % 4]);
                            }
                            out.write(pongFrame);
                            out.flush();
                            continue;
                        }
                        if (opcode == 0x01 && onMessage != null) {
                            String text = new String(payload, StandardCharsets.UTF_8);
                            onMessage.accept(text);
                        }
                    }
                } catch (Exception ignored) {
                    try {
                        Thread.sleep(2500);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }, "Laundry-WS-Listener");
        t.setDaemon(true);
        t.start();
    }

    public void stop() {
        running = false;
    }

    public static String expectedAccept(String key) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-1");
        byte[] digest = md.digest((key + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11").getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(digest);
    }
}