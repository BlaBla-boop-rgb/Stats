package dev.overview;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class OverviewPayloads {
	private OverviewPayloads() {
	}

	/** Client -> Server: "Schick mir die Infos über Spieler X". */
	public record Request(String targetName) implements CustomPacketPayload {
		public static final Type<Request> TYPE = new Type<>(Identifier.fromNamespaceAndPath(PlayerOverview.MOD_ID, "request"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.ofMember(
				(payload, buf) -> buf.writeUtf(payload.targetName()),
				buf -> new Request(buf.readUtf()));

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Server -> Client: Antwort mit Status und ggf. Daten. */
	public record Response(int status, String targetName, OverviewData data) implements CustomPacketPayload {
		public static final int OK = 0;
		public static final int NOT_FOUND = 1;
		public static final int DENIED = 2;

		public static final Type<Response> TYPE = new Type<>(Identifier.fromNamespaceAndPath(PlayerOverview.MOD_ID, "response"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Response> CODEC = StreamCodec.ofMember(
				(payload, buf) -> {
					buf.writeVarInt(payload.status());
					buf.writeUtf(payload.targetName());

					if (payload.status() == OK) {
						payload.data().write(buf);
					}
				},
				buf -> {
					int status = buf.readVarInt();
					String name = buf.readUtf();
					return new Response(status, name, status == OK ? OverviewData.read(buf) : null);
				});

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}
