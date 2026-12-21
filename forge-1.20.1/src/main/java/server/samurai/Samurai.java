package server.samurai;

import java.util.*;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.registries.*;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraft.commands.Commands;
import net.spell_engine.api.item.SpellItemData;
import net.minecraft.world.level.Level;
import net.spell_engine.api.spell.container.SpellContainer;
import net.spell_engine.api.spell.event.*;
import net.spell_engine.internals.casting.SpellCast;

@Mod(Samurai.ID)
public final class Samurai {
 public static final String ID="samurai_rpg";
 public static final List<String> SKILLS=List.of("parry","issen","noto","tenko","shinto_mekkyaku","bushido","full_moon");
 public static ResourceLocation id(String path){return new ResourceLocation(ID,path);}
 public static final DeferredRegister<Item> ITEMS=DeferredRegister.create(Registries.ITEM,ID);
 public static final DeferredRegister<net.minecraft.core.particles.ParticleType<?>> PARTICLES=DeferredRegister.create(Registries.PARTICLE_TYPE,ID);
 public static final RegistryObject<net.minecraft.core.particles.SimpleParticleType> BLADE=PARTICLES.register("blade",()->new net.minecraft.core.particles.SimpleParticleType(false){});
 public static final RegistryObject<net.minecraft.core.particles.SimpleParticleType> SAKURA_PETAL=PARTICLES.register("sakura_petal",()->new net.minecraft.core.particles.SimpleParticleType(false){});
 public static final DeferredRegister<MobEffect> EFFECTS=DeferredRegister.create(Registries.MOB_EFFECT,ID);
 public static final RegistryObject<MobEffect> PARRY=EFFECTS.register("parry",()->new Buff(0x9E263F));
 public static final RegistryObject<MobEffect> NOTO=EFFECTS.register("noto",()->new Buff(0x8C2946));
 public static final RegistryObject<MobEffect> SHINTO=EFFECTS.register("shinto_mekkyaku",()->new Buff(0xA53B54));
 public static final RegistryObject<MobEffect> BUSHIDO=EFFECTS.register("bushido",()->new Bushido());
 public static SpellContainer access(boolean practice){
  if(practice)return new SpellContainer(SpellContainer.ContentType.CONTAINED,"","",0,SKILLS.stream().map(s->ID+":"+s).toList());
  return net.spell_engine.api.spell.container.SpellContainers.forMeleeWeapon().withSpell(ID+":parry");
 }
 public static final RegistryObject<Katana> PRACTICE=ITEMS.register("practice_katana",()->new Katana(true));
 public static final RegistryObject<Item> BOOK=ITEMS.register("samurai_book",()->new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)){
  @Override public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand h){if(net.minecraftforge.fml.ModList.get().isLoaded("puffish_skills")&&p instanceof ServerPlayer sp)ReworkIntegration.openClassTree(sp);return InteractionResultHolder.sidedSuccess(p.getItemInHand(h),l.isClientSide);}
 });
 public static final DeferredRegister<CreativeModeTab> TABS=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,ID);
 static{KatanaVariants.register();WeaponPassives.init();SamuraiArmor.register();TABS.register("samurai",()->CreativeModeTab.builder().title(Component.translatable("itemGroup."+ID)).icon(()->new ItemStack(KatanaVariants.DIAMOND.get())).displayItems((p,o)->{o.accept(SamuraiBookIntegration.book());o.accept(PRACTICE.get());for(var item:KatanaVariants.ALL)o.accept(item.get());for(var set:SamuraiArmor.SETS.values())for(var item:set)o.accept(item.get());}).build());}
 public Samurai(){
  IEventBus bus=FMLJavaModLoadingContext.get().getModEventBus();
  LegacyIds.registerAliases();
  ITEMS.register(bus);PARTICLES.register(bus);bus.addListener(Visuals::register);EFFECTS.register(bus);TABS.register(bus);ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER,Settings.SPEC,"server-samurai-server.toml");
  bus.addListener(SamuraiArmor::addArmoryDataPack);
  bus.addListener(this::setup);if(net.minecraftforge.fml.ModList.get().isLoaded("skill_tree_rpgs")&&net.minecraftforge.fml.ModList.get().isLoaded("puffish_skills"))ReworkIntegration.register(bus);TreeData.register(bus);TreeCombat.register();CombatData.register(bus);WeaponData.register(bus);ArmorData.register(bus);WeaponPassives.register();Combat.register();MinecraftForge.EVENT_BUS.addListener(this::commands);
  bus.post(new server.samurai.forge.RegisterPayloadHandlersEvent());
 }
 void setup(FMLCommonSetupEvent e){e.enqueueWork(()->{
  for(String s:SKILLS)SpellHandlers.registerCustomDelivery(id(s),(world,spell,caster,targets,context,pos)->caster instanceof ServerPlayer p&&Combat.cast(p,s,spell,context));
  SpellEvents.CASTING_ATTEMPT.PRE.register(args->{var key=args.spell().unwrapKey().orElseThrow().location();if(key.getNamespace().equals(ID)&&(!CombatCompat.melee(args.caster().getMainHandItem())||!args.caster().isAlive()||args.caster().isSpectator()||CombatCompat.attackDisabled(args.caster())))return SpellCast.Attempt.none();
   if(key.equals(id("parry"))&&!(args.caster().getMainHandItem().getItem() instanceof Katana))return SpellCast.Attempt.none();
   if(key.equals(id("parry"))&&!net.spell_engine.internals.container.SpellContainerSource.activeSpellsOf(args.caster()).stream().anyMatch(h->h.is(key)))return SpellCast.Attempt.none();return null;});
 });}
 void commands(RegisterCommandsEvent e){e.getDispatcher().register(Commands.literal("samurai").requires(s->s.hasPermission(2)).then(Commands.literal("kit").executes(c->{var p=c.getSource().getPlayerOrException();p.getInventory().add(new ItemStack(PRACTICE.get()));p.getInventory().add(SamuraiBookIntegration.book());for(var item:KatanaVariants.ALL)p.getInventory().add(new ItemStack(item.get()));for(var set:SamuraiArmor.SETS.values())for(var item:set)p.getInventory().add(new ItemStack(item.get()));return 1;})));}
 public static final RegistryObject<MobEffect> TREE_DISCIPLINE=EFFECTS.register("tree_discipline",()->new TreeBuff());
 public static final RegistryObject<MobEffect> TREE_FLOW=EFFECTS.register("tree_flow",()->new TreeBuff());
 public static final RegistryObject<MobEffect> TREE_SUNRISE=EFFECTS.register("tree_sunrise",()->new TreeBuff());
 public static final RegistryObject<MobEffect> TREE_LIGHT=EFFECTS.register("tree_light",()->new TreeBuff());
 public static final RegistryObject<MobEffect> TREE_WIND=EFFECTS.register("tree_wind",()->new TreeBuff());
 public static final RegistryObject<MobEffect> TREE_HEATED_BLADE=EFFECTS.register("tree_heated_blade",()->new TreeBuff());
 public static final class TreeBuff extends Buff {public TreeBuff(){super(0xB53446);net.spell_engine.api.effect.Synchronized.configure(this,true);}}
 public static class Buff extends MobEffect{public Buff(int c){super(MobEffectCategory.BENEFICIAL,c);}}
 public static final class Bushido extends Buff{
  public Bushido(){super(0xBA3A45);net.spell_engine.api.effect.Synchronized.configure(this,true);}
  @Override public void addAttributeModifiers(net.minecraft.world.entity.LivingEntity entity,AttributeMap attrs,int amplifier){}
  @Override public boolean isDurationEffectTick(int duration,int amplifier){return true;}
  @Override public void applyEffectTick(net.minecraft.world.entity.LivingEntity entity,int amplifier){if(!entity.level().isClientSide)CombatData.bushido(entity);}
  static Attribute crit(String name){return CriticalCompat.available()?net.minecraft.core.registries.BuiltInRegistries.ATTRIBUTE.get(new ResourceLocation("critical_strike:"+name)):null;}
  static void put(AttributeMap m,Attribute a,String name,double value,AttributeModifier.Operation op){var x=m.getInstance(a);if(x!=null){var existing=x.getModifier(server.samurai.forge.AttributesCompat.uuid(id(name)));if(existing!=null&&existing.getAmount()==value&&existing.getOperation()==op)return;x.removeModifier(server.samurai.forge.AttributesCompat.uuid(id(name)));x.addTransientModifier(server.samurai.forge.AttributesCompat.modifier(id(name),value,op));}}
  @Override public void removeAttributeModifiers(net.minecraft.world.entity.LivingEntity entity,AttributeMap attrs,int amplifier){for(var a:Arrays.asList(Attributes.ATTACK_DAMAGE,Attributes.MOVEMENT_SPEED,Attributes.ATTACK_SPEED,crit("chance"),crit("damage"))){if(a==null)continue;var x=attrs.getInstance(a);if(x!=null)for(String n:List.of("attack_damage","speed","attack_speed","crit_chance","crit_damage"))x.removeModifier(server.samurai.forge.AttributesCompat.uuid(id(n)));}}
 }
 public static class Katana extends SwordItem {
  public static UUID baseDamageId(){return BASE_ATTACK_DAMAGE_UUID;}
  public static UUID baseSpeedId(){return BASE_ATTACK_SPEED_UUID;}
  public Katana(boolean practice){this(practice,Tiers.DIAMOND,false);}
  public Katana(boolean practice,Tier tier,boolean fireResistant){this(practice,tier,fireResistant,null);}
  public Katana(boolean practice,Tier tier,boolean fireResistant,String passive){super(tier,3,-2.2f,passiveProperties(practice,tier,fireResistant,passive));}
  static Item.Properties passiveProperties(boolean practice,Tier tier,boolean fireResistant,String passive){var props=properties(practice,tier,fireResistant);if(passive!=null)SpellItemData.defaults(props).spellContainer(access(false).withAdditionalSpell(List.of(ID+":"+passive)));return props;}
  static Item.Properties properties(boolean practice,Tier tier,boolean fireResistant){
   var props=new Item.Properties().durability(tier.getUses()).rarity(practice?Rarity.EPIC:Rarity.RARE);
   SpellItemData.defaults(props).spellContainer(access(practice));return fireResistant?props.fireResistant():props;
  }
  @Override public void appendHoverText(ItemStack s,Level c,List<Component> lines,TooltipFlag f){if(s.is(PRACTICE.get()))lines.add(Component.translatable("samurai.practice"));}
 }
}

