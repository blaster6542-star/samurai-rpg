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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.*;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.minecraft.commands.Commands;
import net.spell_engine.api.spell.SpellDataComponents;
import net.spell_engine.api.spell.container.SpellContainer;
import net.spell_engine.api.spell.event.*;
import net.spell_engine.internals.casting.SpellCast;

@Mod(Samurai.ID)
public final class Samurai {
 public static final String ID="samurai_rpg";
 public static final List<String> SKILLS=List.of("parry","issen","noto","tenko","shinto_mekkyaku","bushido","full_moon");
 public static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath(ID,path);}
 public static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(ID);
 public static final DeferredRegister<net.minecraft.core.particles.ParticleType<?>> PARTICLES=DeferredRegister.create(Registries.PARTICLE_TYPE,ID);
 public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>,net.minecraft.core.particles.SimpleParticleType> BLADE=PARTICLES.register("blade",()->new net.minecraft.core.particles.SimpleParticleType(false){});
 public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>,net.minecraft.core.particles.SimpleParticleType> SAKURA_PETAL=PARTICLES.register("sakura_petal",()->new net.minecraft.core.particles.SimpleParticleType(false){});
 public static final DeferredRegister<MobEffect> EFFECTS=DeferredRegister.create(Registries.MOB_EFFECT,ID);
 public static final DeferredHolder<MobEffect,MobEffect> PARRY=EFFECTS.register("parry",()->new Buff(0x9E263F));
 public static final DeferredHolder<MobEffect,MobEffect> NOTO=EFFECTS.register("noto",()->new Buff(0x8C2946));
 public static final DeferredHolder<MobEffect,MobEffect> SHINTO=EFFECTS.register("shinto_mekkyaku",()->new Buff(0xA53B54));
 public static final DeferredHolder<MobEffect,MobEffect> BUSHIDO=EFFECTS.register("bushido",()->new Bushido());
 public static SpellContainer access(boolean practice){
  if(practice)return new SpellContainer(SpellContainer.ContentType.CONTAINED,"","",0,SKILLS.stream().map(s->ID+":"+s).toList());
  return net.spell_engine.api.spell.container.SpellContainers.forMeleeWeapon().withSpell(ID+":parry");
 }
 public static final DeferredItem<Katana> PRACTICE=ITEMS.register("practice_katana",()->new Katana(true));
 public static final DeferredItem<Item> BOOK=ITEMS.register("samurai_book",()->new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)){
  @Override public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand h){if(net.neoforged.fml.ModList.get().isLoaded("puffish_skills")&&p instanceof ServerPlayer sp)ReworkIntegration.openClassTree(sp);return InteractionResultHolder.sidedSuccess(p.getItemInHand(h),l.isClientSide);}
 });
 public static final DeferredRegister<CreativeModeTab> TABS=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,ID);
 static{KatanaVariants.register();WeaponPassives.init();SamuraiArmor.register();TABS.register("samurai",()->CreativeModeTab.builder().title(Component.translatable("itemGroup."+ID)).icon(()->new ItemStack(KatanaVariants.DIAMOND.get())).displayItems((p,o)->{o.accept(SamuraiBookIntegration.book());o.accept(PRACTICE.get());for(var item:KatanaVariants.ALL)o.accept(item.get());for(var set:SamuraiArmor.SETS.values())for(var item:set)o.accept(item.get());}).build());}
 public Samurai(IEventBus bus,ModContainer container){
  LegacyIds.registerAliases();
  SamuraiArmor.MATERIALS.register(bus);ITEMS.register(bus);PARTICLES.register(bus);bus.addListener(Visuals::register);EFFECTS.register(bus);TABS.register(bus);container.registerConfig(ModConfig.Type.SERVER,Settings.SPEC,"server-samurai-server.toml");
  bus.addListener(this::setup);if(net.neoforged.fml.ModList.get().isLoaded("skill_tree_rpgs")&&net.neoforged.fml.ModList.get().isLoaded("puffish_skills"))ReworkIntegration.register(bus);TreeData.register(bus);TreeCombat.register();CombatData.register(bus);WeaponData.register(bus);ArmorData.register(bus);WeaponPassives.register();Combat.register();NeoForge.EVENT_BUS.addListener(this::commands);
 }
 void setup(FMLCommonSetupEvent e){e.enqueueWork(()->{
  for(String s:SKILLS)SpellHandlers.registerCustomDelivery(id(s),(world,spell,caster,targets,context,pos)->caster instanceof ServerPlayer p&&Combat.cast(p,s,spell,context));
  SpellEvents.CASTING_ATTEMPT.PRE.register(args->{var key=args.spell().unwrapKey().orElseThrow().location();if(key.getNamespace().equals(ID)&&(!CombatCompat.melee(args.caster().getMainHandItem())||!args.caster().isAlive()||args.caster().isSpectator()||CombatCompat.attackDisabled(args.caster())))return SpellCast.Attempt.none();
   if(key.equals(id("parry"))&&!(args.caster().getMainHandItem().getItem() instanceof Katana))return SpellCast.Attempt.none();
   if(key.equals(id("parry"))&&!net.spell_engine.internals.container.SpellContainerSource.activeSpellsOf(args.caster()).stream().anyMatch(h->h.is(key)))return SpellCast.Attempt.none();return null;});
 });}
 void commands(RegisterCommandsEvent e){e.getDispatcher().register(Commands.literal("samurai").requires(s->s.hasPermission(2)).then(Commands.literal("kit").executes(c->{var p=c.getSource().getPlayerOrException();p.getInventory().add(new ItemStack(PRACTICE.get()));p.getInventory().add(SamuraiBookIntegration.book());for(var item:KatanaVariants.ALL)p.getInventory().add(new ItemStack(item.get()));for(var set:SamuraiArmor.SETS.values())for(var item:set)p.getInventory().add(new ItemStack(item.get()));return 1;})));}
 public static final DeferredHolder<MobEffect,MobEffect> TREE_DISCIPLINE=EFFECTS.register("tree_discipline",()->new TreeBuff());
 public static final DeferredHolder<MobEffect,MobEffect> TREE_FLOW=EFFECTS.register("tree_flow",()->new TreeBuff());
 public static final DeferredHolder<MobEffect,MobEffect> TREE_SUNRISE=EFFECTS.register("tree_sunrise",()->new TreeBuff());
 public static final DeferredHolder<MobEffect,MobEffect> TREE_LIGHT=EFFECTS.register("tree_light",()->new TreeBuff());
 public static final DeferredHolder<MobEffect,MobEffect> TREE_WIND=EFFECTS.register("tree_wind",()->new TreeBuff());
 public static final DeferredHolder<MobEffect,MobEffect> TREE_HEATED_BLADE=EFFECTS.register("tree_heated_blade",()->new TreeBuff());
 public static final class TreeBuff extends Buff {public TreeBuff(){super(0xB53446);net.spell_engine.api.effect.Synchronized.configure(this,true);}}
 public static class Buff extends MobEffect{public Buff(int c){super(MobEffectCategory.BENEFICIAL,c);}}
 public static final class Bushido extends Buff{
  public Bushido(){super(0xBA3A45);}
  @Override public void addAttributeModifiers(AttributeMap attrs,int amplifier){}
  @Override public boolean shouldApplyEffectTickThisTick(int duration,int amplifier){return true;}
  @Override public boolean applyEffectTick(net.minecraft.world.entity.LivingEntity entity,int amplifier){if(!entity.level().isClientSide)CombatData.bushido(entity);return true;}
  static Holder<Attribute> crit(String name){return CriticalCompat.available()?net.minecraft.core.registries.BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.parse("critical_strike:"+name)).orElse(null):null;}
  static void put(AttributeMap m,Holder<Attribute> a,String name,double value,AttributeModifier.Operation op){var x=m.getInstance(a);if(x!=null){var existing=x.getModifier(id(name));if(existing!=null&&existing.amount()==value&&existing.operation()==op)return;x.removeModifier(id(name));x.addTransientModifier(new AttributeModifier(id(name),value,op));}}
  @Override public void removeAttributeModifiers(AttributeMap attrs){for(var a:Arrays.asList(Attributes.ATTACK_DAMAGE,Attributes.MOVEMENT_SPEED,Attributes.ATTACK_SPEED,crit("chance"),crit("damage"))){if(a==null)continue;var x=attrs.getInstance(a);if(x!=null)for(String n:List.of("attack_damage","speed","attack_speed","crit_chance","crit_damage"))x.removeModifier(id(n));}}
 }
 public static class Katana extends SwordItem {
  public Katana(boolean practice){this(practice,Tiers.DIAMOND,false);}
  public Katana(boolean practice,Tier tier,boolean fireResistant){this(practice,tier,fireResistant,null);}
  public Katana(boolean practice,Tier tier,boolean fireResistant,String passive){super(tier,passiveProperties(practice,tier,fireResistant,passive));}
  static Item.Properties passiveProperties(boolean practice,Tier tier,boolean fireResistant,String passive){var props=properties(practice,tier,fireResistant);if(passive!=null)props.component(SpellDataComponents.SPELL_CONTAINER,access(false).withAdditionalSpell(List.of(ID+":"+passive)));return props;}
  static Item.Properties properties(boolean practice,Tier tier,boolean fireResistant){
   var props=new Item.Properties().durability(tier.getUses()).rarity(practice?Rarity.EPIC:Rarity.RARE).attributes(SwordItem.createAttributes(tier,3,-2.2f)).component(SpellDataComponents.SPELL_CONTAINER,access(practice));
   return fireResistant?props.fireResistant():props;
  }
  @Override public void appendHoverText(ItemStack s,Item.TooltipContext c,List<Component> lines,TooltipFlag f){if(s.is(PRACTICE.get()))lines.add(Component.translatable("samurai.practice"));}
 }
}

