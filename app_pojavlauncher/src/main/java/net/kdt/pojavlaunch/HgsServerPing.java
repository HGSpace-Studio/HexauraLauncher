package net.kdt.pojavlaunch;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.LinkProperties;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Minimal Minecraft Java Edition Server List Ping (status) client. */
public final class HgsServerPing {
    public static final class Status {
        public final boolean online;
        public final int playersOnline;
        public final int playersMax;
        public final int latencyMs;
        public final String version;
        public final String error;

        private Status(boolean online, int playersOnline, int playersMax, int latencyMs, String version, String error) {
            this.online = online;
            this.playersOnline = playersOnline;
            this.playersMax = playersMax;
            this.latencyMs = latencyMs;
            this.version = version;
            this.error = error;
        }

        public String summary() {
            if (!online) return "无法连接服务器 · 点击直接重试";
            if (playersMax > 0) {
                return "在线 " + playersOnline + " / " + playersMax + " 人 · 延迟 " + latencyMs + " ms";
            }
            return "在线 " + playersOnline + " 人 · 延迟 " + latencyMs + " ms";
        }
    }

    private HgsServerPing() {
    }

    public static Status fetch(Context context, String address) {
        return fetch(address, dnsServers(context));
    }

    public static Status fetch(String address) {
        return fetch(address, null);
    }

    private static Status fetch(String address, List<InetAddress> dnsServers) {
        String host = address == null ? "" : address.trim();
        int port = 25565;
        boolean explicitPort = false;
        if (host.startsWith("[")) {
            int end = host.indexOf(']');
            if (end > 0) {
                String rest = host.substring(end + 1);
                host = host.substring(1, end);
                if (rest.startsWith(":") && rest.length() > 1) {
                    try {
                        port = Integer.parseInt(rest.substring(1));
                        explicitPort = true;
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        } else {
            int first = host.indexOf(':');
            int last = host.lastIndexOf(':');
            if (last > 0 && first == last) {
                try {
                    port = Integer.parseInt(host.substring(last + 1));
                    host = host.substring(0, last);
                    explicitPort = true;
                } catch (NumberFormatException ignored) {
                }
            }
        }
        if (host.isEmpty() || port < 1 || port > 65535) {
            return new Status(false, 0, 0, 0, "", "invalid address");
        }
        String originalHost = host;
        String connectHost = host;
        int connectPort = port;
        boolean numeric = host.matches("[0-9.]+") || host.contains(":");
        if (!explicitPort && !numeric) {
            SrvRecord srv = resolveSrv(host, dnsServers);
            if (srv != null) {
                connectHost = srv.target;
                connectPort = srv.port;
            }
        }
        long started = System.nanoTime();
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(connectHost, connectPort), 3500);
            socket.setSoTimeout(3500);
            OutputStream rawOut = socket.getOutputStream();
            DataOutputStream out = new DataOutputStream(rawOut);
            byte[] handshake = handshakePayload(originalHost, connectPort);
            writeVarInt(out, handshake.length);
            out.write(handshake);
            out.write(new byte[]{1, 0});
            out.flush();

            InputStream rawIn = socket.getInputStream();
            DataInputStream in = new DataInputStream(rawIn);
            int length = readVarInt(in);
            if (length <= 0 || length > 4 * 1024 * 1024) throw new IOException("invalid status length");
            int packetId = readVarInt(in);
            if (packetId != 0) throw new IOException("unexpected packet " + packetId);
            String json = readString(in);
            int latency = (int) Math.max(1L, (System.nanoTime() - started) / 1_000_000L);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            int online = 0;
            int max = 0;
            JsonElement players = root.get("players");
            if (players != null && players.isJsonObject()) {
                JsonObject playersObject = players.getAsJsonObject();
                if (playersObject.has("online")) online = playersObject.get("online").getAsInt();
                if (playersObject.has("max")) max = playersObject.get("max").getAsInt();
            }
            String version = "";
            JsonElement versionElement = root.get("version");
            if (versionElement != null && versionElement.isJsonObject() && versionElement.getAsJsonObject().has("name")) {
                version = versionElement.getAsJsonObject().get("name").getAsString();
            }
            return new Status(true, online, max, latency, version, null);
        } catch (Throwable error) {
            return new Status(false, 0, 0, 0, "", error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage());
        } finally {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }

    private static final class SrvRecord {
        final String target;
        final int port;
        final int priority;
        final int weight;
        SrvRecord(String target, int port, int priority, int weight) {
            this.target = target; this.port = port; this.priority = priority; this.weight = weight;
        }
    }

    private static List<InetAddress> dnsServers(Context context) {
        List<InetAddress> servers = new ArrayList<>();
        if (context != null) {
            try {
                ConnectivityManager manager = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
                if (manager != null) {
                    for (android.net.Network network : manager.getAllNetworks()) {
                        LinkProperties properties = manager.getLinkProperties(network);
                        if (properties != null) {
                            for (InetAddress address : properties.getDnsServers()) {
                                if (address != null && !servers.contains(address)) servers.add(address);
                            }
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return servers;
    }

    private static SrvRecord resolveSrv(String host, List<InetAddress> systemDns) {
        List<InetAddress> servers = new ArrayList<>();
        if (systemDns != null) {
            for (InetAddress address : systemDns) if (address != null && !servers.contains(address)) servers.add(address);
        }
        try {
            servers.add(InetAddress.getByName("223.5.5.5"));
            servers.add(InetAddress.getByName("119.29.29.29"));
        } catch (Throwable ignored) {
        }
        String queryName = "_minecraft._tcp." + host;
        for (InetAddress server : servers) {
            try {
                SrvRecord record = querySrv(server, queryName);
                if (record != null) return record;
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static SrvRecord querySrv(InetAddress dnsServer, String name) throws IOException {
        int id = (int) (System.nanoTime() & 0xFFFF);
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(buffer);
        out.writeShort(id);
        out.writeShort(0x0100);
        out.writeShort(1);
        out.writeShort(0);
        out.writeShort(0);
        out.writeShort(0);
        for (String label : name.split("\\.")) {
            byte[] bytes = label.getBytes(StandardCharsets.UTF_8);
            out.writeByte(bytes.length);
            out.write(bytes);
        }
        out.writeByte(0);
        out.writeShort(33);
        out.writeShort(1);
        byte[] request = buffer.toByteArray();
        DatagramSocket socket = new DatagramSocket();
        try {
            socket.setSoTimeout(1800);
            socket.send(new DatagramPacket(request, request.length, dnsServer, 53));
            byte[] response = new byte[1024];
            DatagramPacket packet = new DatagramPacket(response, response.length);
            socket.receive(packet);
            DataInputStream in = new DataInputStream(new java.io.ByteArrayInputStream(response, 0, packet.getLength()));
            if (in.readUnsignedShort() != id) return null;
            int flags = in.readUnsignedShort();
            if ((flags & 0x000F) != 0) return null;
            int questions = in.readUnsignedShort();
            int answers = in.readUnsignedShort();
            in.readUnsignedShort();
            in.readUnsignedShort();
            for (int i = 0; i < questions; i++) {
                skipName(in);
                in.readUnsignedShort();
                in.readUnsignedShort();
            }
            SrvRecord best = null;
            for (int i = 0; i < answers; i++) {
                skipName(in);
                int type = in.readUnsignedShort();
                in.readUnsignedShort();
                in.readInt();
                int length = in.readUnsignedShort();
                int recordEnd = in.available() - length;
                if (type == 33 && length >= 7) {
                    int priority = in.readUnsignedShort();
                    int weight = in.readUnsignedShort();
                    int port = in.readUnsignedShort();
                    String target = readName(in);
                    if (!target.isEmpty() && port > 0) {
                        SrvRecord candidate = new SrvRecord(target, port, priority, weight);
                        if (best == null || candidate.priority < best.priority
                                || (candidate.priority == best.priority && candidate.weight > best.weight)) {
                            best = candidate;
                        }
                    }
                }
                while (in.available() > recordEnd) in.readByte();
            }
            return best;
        } finally {
            socket.close();
        }
    }

    private static void skipName(DataInputStream in) throws IOException {
        int length = in.readUnsignedByte();
        while (length > 0) {
            if ((length & 0xC0) == 0xC0) {
                in.readUnsignedByte();
                return;
            }
            for (int i = 0; i < length; i++) in.readByte();
            length = in.readUnsignedByte();
        }
    }

    private static String readName(DataInputStream in) throws IOException {
        StringBuilder result = new StringBuilder();
        while (true) {
            int length = in.readUnsignedByte();
            if (length == 0) break;
            if ((length & 0xC0) == 0xC0) {
                in.readUnsignedByte();
                break;
            }
            byte[] bytes = new byte[length];
            in.readFully(bytes);
            if (result.length() > 0) result.append('.');
            result.append(new String(bytes, StandardCharsets.UTF_8));
        }
        return result.toString();
    }

    private static byte[] handshakePayload(String host, int port) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(buffer);
        writeVarInt(out, 0x00);
        writeVarInt(out, 769);
        byte[] hostBytes = host.getBytes(StandardCharsets.UTF_8);
        writeVarInt(out, hostBytes.length);
        out.write(hostBytes);
        out.writeShort(port);
        writeVarInt(out, 1);
        return buffer.toByteArray();
    }

    private static void writeVarInt(DataOutputStream out, int value) throws IOException {
        int v = value;
        while ((v & ~0x7F) != 0) {
            out.write((v & 0x7F) | 0x80);
            v >>>= 7;
        }
        out.write(v);
    }

    private static int readVarInt(DataInputStream in) throws IOException {
        int result = 0;
        int shift = 0;
        while (shift < 35) {
            int b = in.read();
            if (b < 0) throw new EOFException("unexpected end of stream");
            result |= (b & 0x7F) << shift;
            if ((b & 0x80) == 0) return result;
            shift += 7;
        }
        throw new IOException("varint too big");
    }

    private static String readString(DataInputStream in) throws IOException {
        int length = readVarInt(in);
        if (length < 0 || length > 4 * 1024 * 1024) throw new IOException("invalid string length");
        byte[] bytes = new byte[length];
        in.readFully(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
