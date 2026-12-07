# Integration Hooks for Update-6.2

Extract this archive into your repository root on a new branch:

```bash
git checkout Update-6.2
```

None of these files overwrite existing `Update-6.2` sources. Wire them in with these 4 hooks:

## 1. Payload Registration (`ModBusEvents.java` or `BinderNetwork.java`)
Inside your `RegisterPayloadHandlersEvent` listener:
```java
```

## 2. Common Gameplay Events (`CommonForgeEvents.java` or mod constructor on `NeoForge.EVENT_BUS`)
```java
```

## 3. Client Tick Input (`BinderClient.java` or client event subscriber)
Inside your `ClientTickEvent.Post` listener:
```java
```
And on client disconnect (`ClientPlayerNetworkEvent.LoggingOut`):
```java
```

## 4. Mixin Registration (`src/main/resources/ageless_arsenals.mixins.json`)
```json
"client": [
]
```

## 5. Casting an Ability from Your Existing Keybind / HUD
```java
PacketDistributor.sendToServer(
);
```
