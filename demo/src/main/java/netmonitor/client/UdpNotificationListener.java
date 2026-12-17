package netmonitor.client;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;

public class UdpNotificationListener implements Runnable {

    private final DatagramSocket socketUdp;

    public UdpNotificationListener(DatagramSocket socketUdp) {
        this.socketUdp = socketUdp;
    }

    @Override
    public void run() {
        byte[] buffer = new byte[1024];

        while (!socketUdp.isClosed()) {
            DatagramPacket paquet = new DatagramPacket(buffer, buffer.length);
            try {
                socketUdp.receive(paquet);
                String text = new String(
                        paquet.getData(), 0, paquet.getLength(), StandardCharsets.UTF_8);
                System.out.println("\n[ALERTA UDP] " + text);
            } catch (SocketException e) {
                if (socketUdp.isClosed()) {
                    break;
                }
                System.err.println("Error de socket UDP: " + e.getMessage());
                break;
            } catch (IOException e) {
                System.err.println("Error rebent notificació UDP: " + e.getMessage());
                break;
            }
        }
    }
}