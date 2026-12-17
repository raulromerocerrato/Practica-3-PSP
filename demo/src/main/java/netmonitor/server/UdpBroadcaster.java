package netmonitor.server;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class UdpBroadcaster {

    private static final int PORT_UDP = 6000;

    private final DatagramSocket socket;
    private final ClientRegistry registry;

    public UdpBroadcaster(ClientRegistry registry) throws SocketException {
        this.registry = registry;
        this.socket = new DatagramSocket(PORT_UDP);
    }

    public void enviarATots(String missatge) {
        byte[] dades = missatge.getBytes(StandardCharsets.UTF_8);
        List<ClientInfo> clients = registry.obtenirCopiaClients();
        for (ClientInfo client : clients) {
            enviar(dades, client);
        }
    }

    private void enviar(byte[] dades, ClientInfo client) {
        DatagramPacket paquet = new DatagramPacket(
                dades, dades.length, client.getAddress(), client.getUdpPort());
        try {
            synchronized (socket) {
                socket.send(paquet);
            }
        } catch (IOException e) {
            System.err.println("No s'ha pogut notificar " + client + ": " + e.getMessage());
        }
    }

    public void tancar() {
        socket.close();
    }

    public static void main(String[] args) throws Exception {
        ClientRegistry registry = new ClientRegistry();
        registry.registrarClient(new ClientInfo(InetAddress.getByName("127.0.0.1"), 7000));

        UdpBroadcaster broadcaster = new UdpBroadcaster(registry);

        try (DatagramSocket receptor = new DatagramSocket(7000)) {
            receptor.setSoTimeout(2000);

            broadcaster.enviarATots("NEW_CLIENT|127.0.0.1 s'ha connectat");

            byte[] buffer = new byte[1024];
            DatagramPacket rebut = new DatagramPacket(buffer, buffer.length);
            receptor.receive(rebut);
            System.out.println("Rebut: " + new String(
                    rebut.getData(), 0, rebut.getLength(), StandardCharsets.UTF_8));
        } finally {
            broadcaster.tancar();
        }
    }
}