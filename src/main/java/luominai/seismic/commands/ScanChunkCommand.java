package luominai.seismic.commands;

import com.mojang.brigadier.CommandDispatcher;
import luominai.seismic.Seismic;
import luominai.seismic.network.ChunkScanS2CPacket;
import luominai.seismic.storage.ChunkScan;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public class ScanChunkCommand {
    public static void run(ServerLevel level, int x1, int z1) {
        ChunkScan data = Seismic.getScanner(level.dimension()).scanChunk(x1, z1, level.dimension());
        ChunkScanS2CPacket packet = new ChunkScanS2CPacket(data, level.dimension());
        for (ServerPlayer player : PlayerLookup.level(level)) {
            ServerPlayNetworking.send(player, packet);
        }
    }

    public static void run(ServerLevel level, int x1, int z1, int x2, int z2) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                run(level, x, z);
            }
        }
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext registryAccess, Commands.CommandSelection environment) {
        dispatcher.register(Commands.literal("scan_chunk")
                .then(Commands.argument("x1", IntegerArgument.integer())
                        .then(Commands.argument("z1", IntegerArgument.integer())
                                .executes(context -> {
                                    CompletableFuture.supplyAsync(() -> {
                                        long startTime = System.nanoTime();
                                        int x = IntegerArgument.getInteger(context, "x1");
                                        int z = IntegerArgument.getInteger(context, "z1");
                                        ServerLevel level = context.getSource().getLevel();
                                        run(level, x, z);
                                        long elapsedTime = System.nanoTime() - startTime;
                                        long millis = TimeUnit.NANOSECONDS.toMillis(elapsedTime);
                                        context.getSource().sendSuccess(() ->
                                                        Component.literal("Scanned chunk [%s,%s] in %sms".formatted( x, z, millis)),
                                                false
                                        );
                                        return null;
                                    });
                                    return 1;
                                })
                                .then(Commands.argument("x2", IntegerArgument.integer())
                                        .then(Commands.argument("z2", IntegerArgument.integer())
                                                .executes(context -> {
                                                    long startTime = System.nanoTime();
                                                    int x1 = IntegerArgument.getInteger(context, "x1");
                                                    int z1 = IntegerArgument.getInteger(context, "z1");
                                                    int x2 = IntegerArgument.getInteger(context, "x2");
                                                    int z2 = IntegerArgument.getInteger(context, "z2");
                                                    ServerLevel level = context.getSource().getLevel();
                                                    run(level, x1, z1, x2, z2);
                                                    long elapsedTime = System.nanoTime() - startTime;
                                                    long millis = TimeUnit.NANOSECONDS.toMillis(elapsedTime);
                                                    context.getSource().sendSuccess(() ->
                                                                    Component.literal("Scanned chunks [%s,%s] - [%s, %s] in %sms".formatted(x1, z1, x2, z2, millis)),
                                                            false
                                                    );
                                                    return 1;
                                                })))
                        )
                )
        );
    }
}
