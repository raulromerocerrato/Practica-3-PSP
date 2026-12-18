package netmonitor.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.DatagramSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class TcpClient {

    private static final String HOST = "127.0.0.1";
    private static final int PORT_TCP = 5000;

    public static void main(String[] args) {
        Socket socketTcp = null;
        DatagramSocket socketUdp = null;
        Thread filListener = null;

        try {
            socketTcp = new Socket(HOST, PORT_TCP);
            socketUdp = new DatagramSocket();
            int portUdp = socketUdp.getLocalPort();

            PrintWriter out = new PrintWriter(
                    new OutputStreamWriter(socketTcp.getOutputStream(), StandardCharsets.UTF_8), true);
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(socketTcp.getInputStream(), StandardCharsets.UTF_8));

            out.println("UDPPORT " + portUdp);

            filListener = new Thread(new UdpNotificationListener(socketUdp));
            filListener.start();

            menu(out, in);

        } catch (IOException e) {
            System.err.println("Error de comunicació amb el servidor: " + e.getMessage());
        } finally {
            tancar(socketTcp, socketUdp, filListener);
        }
    }

    private static void menu(PrintWriter out, BufferedReader in) throws IOException {
        try (Scanner teclat = new Scanner(System.in)) {
            boolean sortir = false;

            while (!sortir) {
                mostrarMenu();
                if (!teclat.hasNextLine()) {
                    break;
                }
                String opcio = teclat.nextLine().trim();
                String comanda;

                switch (opcio) {
                    case "1":
                        comanda = "TIME";
                        break;
                    case "2":
                        System.out.print("Text: ");
                        String text = teclat.nextLine().trim();
                        if (text.isEmpty()) {
                            System.out.println("El text no pot estar buit.");
                            continue;
                        }
                        comanda = "ECHO " + text;
                        break;
                    case "3":
                        comanda = "COUNT";
                        break;
                    case "4":
                        comanda = "BYE";
                        break;
                    case "5":
                        comanda = "SHUTDOWN";
                        break;
                    default:
                        System.out.println("Opció no vàlida.");
                        continue;
                }

                out.println(comanda);

                String resposta;
                try {
                    resposta = in.readLine();
                } catch (IOException e) {
                    resposta = null;
                }

                if (resposta == null) {
                    System.out.println("El servidor ha tancat la connexió.");
                    break;
                }
                System.out.println("Resposta: " + resposta);

                if (comanda.equals("BYE")) {
                    sortir = true;
                }
            }
        }
    }

    private static void mostrarMenu() {
        System.out.println("\n--- NetMonitor ---");
        System.out.println("1. TIME");
        System.out.println("2. ECHO");
        System.out.println("3. COUNT");
        System.out.println("4. BYE");
        System.out.println("5. SHUTDOWN");
        System.out.print("Opció: ");
    }

    private static void tancar(Socket socketTcp, DatagramSocket socketUdp, Thread filListener) {
        if (socketUdp != null) {
            socketUdp.close();
        }
        if (socketTcp != null) {
            try {
                socketTcp.close();
            } catch (IOException e) {
                System.err.println("Error tancant el socket TCP: " + e.getMessage());
            }
        }
        if (filListener != null) {
            try {
                filListener.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}