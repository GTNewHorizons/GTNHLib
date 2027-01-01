# Packets and keybinds

## Send a packet

**1. Write the packet.** It needs a constructor without arguments.

```java
public class PacketSetSpeed implements IPacket {

    private int speed;

    public PacketSetSpeed() {}

    public PacketSetSpeed(int speed) {
        this.speed = speed;
    }

    @Override
    public void encode(PacketBuffer buf) {
        buf.writeInt(speed);
    }

    @Override
    public void decode(PacketBuffer buf) {
        speed = buf.readInt();
    }

    @Override
    public IPacket executeServer(NetHandlerPlayServer handler) {
        EntityPlayerMP player = handler.playerEntity;
        // Check the values here: a player can send anything.
        return null; // or a packet to send back
    }
}
```

This one goes from the client to the server. For the other direction, write `executeClient` and mark it
`@SideOnly(Side.CLIENT)`.

`executeServer` and `executeClient` run on the main game thread, so you can safely use the world there.

**2. Create the channel** and list your packets, in `preInit` or `init`:

```java
public class MyNetwork {

    public static final NetworkChannel CHANNEL = new NetworkChannel("mymod");

    public static void init() {
        CHANNEL.toServer(new PacketSetSpeed());
        CHANNEL.toClient(new PacketShowResult());
    }
}
```

The list must be the same, in the same order, on the client and the server. Do not put it behind a condition.

**3. Send it:**

| From   | Method                                | Who gets it                              |
|--------|---------------------------------------|------------------------------------------|
| Client | `sendToServer(packet)`                | The server                               |
| Server | `sendTo(packet, player)`              | One player                               |
| Server | `sendToAll(packet)`                   | Everyone                                 |
| Server | `sendToAllAround(packet, point)`      | Players near a point                     |
| Server | `sendToDimension(packet, id)`         | Players in a dimension                   |
| Server | `sendToAllTracking(packet, entity)`   | Players who can see an entity            |

To write strings, enums, positions or fluids in a packet, use `NetworkUtils`.

## Read a key press on the server

`SyncedKeybind` tells the server which keys each player presses. You need no packet of your own.

```java
public class MyKeys {

    public static final SyncedKeybind BOOST = SyncedKeybind
            .createConfigurable("key.mymod.boost", "key.categories.mymod", Keyboard.KEY_B);

    private static final IKeyPressedListener ON_BOOST = (player, key, isDown) -> {
        if (isDown) {
            // the player just pressed the key
        }
    };

    public static void init() {
        BOOST.registerGlobalListener(ON_BOOST);
    }
}
```

The key appears in the player's controls menu. The listener runs on the server, once when the key goes down and once
when it goes up.

To know if a key is held right now, call `MyKeys.BOOST.isKeyDown(player)`.

Two rules:

- **Load the class on both sides**, in `preInit` or `init`. The client and the server must create the same keybinds in
  the same order.
- **Keep the listener in a field**, as above. GTNHLib does not hold on to it, so without the field it can disappear while
  the game runs.

To follow a vanilla key, such as jump, write:
`SyncedKeybind.createFromMC(() -> () -> Minecraft.getMinecraft().gameSettings.keyBindJump)`.
