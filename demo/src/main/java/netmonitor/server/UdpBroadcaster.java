package netmonitor.server;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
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
}