package dev.ascendant;

import java.lang.classfile.*;
import java.lang.classfile.instruction.ReturnInstruction;
import java.lang.constant.*;
import java.lang.instrument.*;
import java.security.ProtectionDomain;
import java.util.*;
import java.util.function.Consumer;

/** JDK 25 hooks installed alongside Marrow's 26.4.1 adapter. */
public final class HostAgent implements ClassFileTransformer {
    private static final String MC = "net/minecraft/", ENTITY = MC+"world/entity/";
    private static final String ADAPTER = "com/marrow/mc264/Mc264Adapter";
    private static final String SESSION = "core.Session", CLIENT = "client.Controls";
    private static final Map<String,Map<String,CodeTransform>> hooks = new HashMap<>();

    private static final Set<String> applied=java.util.concurrent.ConcurrentHashMap.newKeySet();
    public static void verifyHooks() throws ClassNotFoundException {
        for (var owner:hooks.entrySet()) {
            Class.forName(owner.getKey().replace('/','.'),false,HostAgent.class.getClassLoader()).getDeclaredMethods();
            for (String method:owner.getValue().keySet()) {
                String key=owner.getKey()+"."+method;
                if (!applied.contains(key)) throw new AssertionError("Missing hook "+key);
            }
        }
        System.out.println("Verified "+applied.size()+" host hooks");
    }
    private static void call(CodeBuilder b, String owner, String name, String descriptor) {
        b.invokestatic(ClassDesc.of("dev.ascendant."+owner), name, MethodTypeDesc.ofDescriptor(descriptor));
    }
    private static void start(String owner, String method, Consumer<CodeBuilder> edit) {
        hooks.computeIfAbsent(owner,k->new HashMap<>()).put(method,new CodeTransform() {
            public void atStart(CodeBuilder b) { edit.accept(b); }
            public void accept(CodeBuilder b, CodeElement e) { b.with(e); }
        });
    }
    private static void end(String owner, String method, Consumer<CodeBuilder> edit) {
        hooks.computeIfAbsent(owner,k->new HashMap<>()).put(method,(b,e)->{
            if (e instanceof ReturnInstruction) edit.accept(b);
            b.with(e);
        });
    }
    public static void premain(String options, Instrumentation instrumentation) {
        end(ENTITY+"EntityTypes","<clinit>",b->call(b,"core.ModRegistry","register","()V"));
        end(MC+"client/renderer/entity/EntityRenderers","bootstrap",b->
            call(b.aload(0),CLIENT,"renderers","(Lnet/minecraft/core/WritableRegistry;)V"));
        end(MC+"client/renderer/entity/player/AvatarRenderer","setupRotations",b->
            call(b.aload(1).aload(2),"client.Animations","root","(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V"));
        end(MC+"client/model/player/PlayerModel","setupAnim",b->
            call(b.aload(0).aload(1),"client.Animations","apply","(Lnet/minecraft/client/model/player/PlayerModel;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V"));
        end(MC+"client/renderer/entity/player/AvatarRenderer","extractRenderState",b->
            call(b.aload(1).aload(2),CLIENT,"costume","(Ljava/lang/Object;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V"));
        end(MC+"commands/Commands","registerVanillaCommands",b->
            call(b.aload(0),"core.AscendantCommands","register","(Lcom/mojang/brigadier/CommandDispatcher;)V"));
        start(ADAPTER,"onClientTick",b->call(b.aload(0),CLIENT,"tick","(Lnet/minecraft/client/Minecraft;)V"));
        end(ADAPTER,"onServerTick",b->call(b.aload(0),SESSION,"tick","(Lnet/minecraft/server/MinecraftServer;)V"));
        start(ADAPTER,"onServerStop",b->call(b,SESSION,"stop","()V"));
        start(ADAPTER,"onServerCustomPayload",b->{
            call(b.aload(0).aload(1),"net.Net","receive","(Lnet/minecraft/server/network/ServerCommonPacketListenerImpl;Lnet/minecraft/network/protocol/common/ServerboundCustomPayloadPacket;)Z");
            b.ifThen(x->x.iconst_1().ireturn());
        });
        start(ADAPTER,"onClientCustomPayload",b->{
            call(b.aload(1),CLIENT,"receive","(Lnet/minecraft/network/protocol/common/ClientboundCustomPayloadPacket;)Z");
            b.ifThen(x->x.iconst_1().ireturn());
        });
        hooks.computeIfAbsent(MC+"client/Options",k->new HashMap<>()).put("<init>",(b,e)->{
            if (e instanceof java.lang.classfile.instruction.FieldInstruction field
                    && field.opcode()==Opcode.PUTFIELD && field.name().equalsString("keyMappings")) {
                call(b,"client.Bindings","append","([Lnet/minecraft/client/KeyMapping;)[Lnet/minecraft/client/KeyMapping;");
            }
            b.with(e);
        });
        start(ENTITY+"item/ItemEntity","playerTouch",b->{
            call(b.aload(1),SESSION,"fast","(Lnet/minecraft/world/entity/player/Player;)Z");
            b.ifThen(x->x.return_());
        });
        start(ENTITY+"Entity","push",b->{
            call(b.aload(0).aload(1),SESSION,"ignorePush","(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)Z");
            b.ifThen(x->x.return_());
        });
        start(ENTITY+"Entity","canCollideWith",b->{
            call(b.aload(0).aload(1),SESSION,"ownFlower","(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)Z");
            b.ifThen(x->x.iconst_0().ireturn());
        });
        start(MC+"client/Minecraft","startAttack",b->{
            call(b,CLIENT,"attack","()Z");
            b.ifThen(x->x.iconst_0().ireturn());
        });
        start(MC+"client/Minecraft","startUseItem",b->{
            call(b.iconst_1(),CLIENT,"claimed","(Z)Z");
            b.ifThen(x->x.return_());
        });
        start(ENTITY+"player/Player","travel",b->{
            call(b.aload(0).aload(1),"core.HeroFlight","travel","(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/phys/Vec3;)Z");
            b.ifThen(x->x.return_());
        });
        start(MC+"server/level/ServerLevel","tickNonPassenger",b->{
            call(b.aload(1),SESSION,"freeze","(Lnet/minecraft/world/entity/Entity;)Z");
            b.ifThen(x->x.return_());
        });
        start(ENTITY+"Mob","setTarget",b->{
            call(b.aload(0).aload(1),SESSION,"target","(Lnet/minecraft/world/entity/Mob;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/entity/LivingEntity;");
            b.astore(1);
        });
        String damage="(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;F)";
        start(ENTITY+"LivingEntity","hurtServer",b->{
            call(b.aload(0).aload(2).fload(3),SESSION,"hurt",damage+"F");
            b.fstore(3).fload(3).fconst_0().fcmpg().ifThen(Opcode.IFLE,x->x.iconst_0().ireturn());
        });
        end(ENTITY+"LivingEntity","actuallyHurt",b->call(b.aload(0).aload(2).fload(3),SESSION,"landed",damage+"V"));
        for (String owner:List.of(ENTITY+"LivingEntity",MC+"server/level/ServerPlayer"))
            start(owner,"die",b->{
                call(b.aload(0).aload(1),SESSION,"death","(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;)Z");
                b.ifThen(x->x.return_());
            });
        start(MC+"server/network/ServerGamePacketListenerImpl","getMaximumFlyingTicks",b->{
            call(b.aload(1),SESSION,"flying","(Lnet/minecraft/world/entity/Entity;)Z");
            b.ifThen(x->x.ldc(Integer.MAX_VALUE).ireturn());
        });
        // Marrow 0.3.2 consults this class from its own transformer during initial load.
        try { Class.forName("com.marrow.hostcore.Mc264Hooks",false,ClassLoader.getSystemClassLoader()); }
        catch (ClassNotFoundException e) { throw new IllegalStateException("Add marrow-agent-core.jar to the classpath",e); }
        instrumentation.addTransformer(new HostAgent());
    }
    @Override public byte[] transform(ClassLoader loader,String name,Class<?> prior,ProtectionDomain domain,byte[] bytes) {
        var methods=hooks.get(name);
        if (methods==null) return null;
        var api=ClassFile.of();
        var model=api.parse(bytes);
        Set<String> changed=new HashSet<>();
        byte[] result=api.transformClass(model,(builder,element)->{
            if (element instanceof MethodModel m && !m.flags().has(java.lang.reflect.AccessFlag.BRIDGE)) {
                var edit=methods.get(m.methodName().stringValue());
                if (m.methodName().equalsString("push") && !m.methodType().equalsString("(Lnet/minecraft/world/entity/Entity;)V")) edit=null;
                if (edit!=null) {
                    changed.add(name+"."+m.methodName().stringValue());
                    builder.transformMethod(m, MethodTransform.transformingCode(edit));
                    return;
                }
            }
            builder.with(element);
        });
        applied.addAll(changed);
        return result;
    }
}
