package server.samurai;

import java.util.*;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.SimpleParticleType;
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
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.Commands;
import net.spell_engine.api.spell.SpellDataComponents;
import net.spell_engine.api.spell.container.SpellContainer;
import net.spell_engine.api.spell.event.*;
import net.spell_engine.internals.casting.SpellCast;

public final class Samurai implements ModInitializer {
 public static final String ID="samurai_rpg";
 public static final List<String> SKILLS=List.of("parry","issen","noto","tenko","shinto_mekkyaku","bushido","full_moon");
 public static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath(ID,path);}
 public static final SimpleParticleType BLADE=Registry.register(BuiltInRegistries.PARTICLE_TYPE,id("blade"),FabricParticleTypes.simple());
 public static final SimpleParticleType SAKURA_PETAL=Registry.register(BuiltInRegistries.PARTICLE_TYPE,id("sakura_petal"),FabricParticleTypes.simple());
 static <T extends Item> T item(String path,T item){return Registry.register(BuiltInRegistries.ITEM,id(path),item);}
 static Holder<MobEffect> effect(String path,MobEffect effect){return Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,id(path),effect);}
 public static final Holder<MobEffect> PARRY=effect("parry",new Buff(0x9E263F));
 public static final Holder<MobEffect> NOTO=effect("noto",new Buff(0x8C2946));
 public static final Holder<MobEffect> SHINTO=effect("shinto_mekkyaku",new Buff(0xA53B54));
 public static final Holder<MobEffect> BUSHIDO=effect("bushido",new Bushido());
 public static SpellContainer access(boolean practice){
  if(practice)return new SpellContainer(SpellContainer.ContentType.CONTAINED,"","",0,SKILLS.stream().map(s->ID+":"+s).toList());
  return net.spell_engine.api.spell.container.SpellContainers.forMeleeWeapon().withSpell(ID+":parry");
 }
 public static final Katana PRACTICE=item("practice_katana",new Katana(true));
 public static final Item BOOK=item("samurai_book",new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)){
  @Override public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand h){if(FabricLoader.getInstance().isModLoaded("puffish_skills")&&p instanceof ServerPlayer sp)ReworkIntegration.openClassTree(sp);return InteractionResultHolder.sidedSuccess(p.getItemInHand(h),l.isClientSide);}
 });
 @Override public void onInitialize(){
  var katanas=KatanaVariants.ALL;
  SamuraiArmor.register();
  Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB,id("samurai"),FabricItemGroup.builder()
   .title(Component.translatable("itemGroup."+ID)).icon(()->new ItemStack(KatanaVariants.DIAMOND))
   .displayItems((parameters,output)->{
    output.accept(SamuraiBookIntegration.book());
    output.accept(PRACTICE);
    katanas.forEach(output::accept);
    SamuraiArmor.SETS.values().forEach(set->set.forEach(output::accept));
    for(String skill:SamuraiBookIntegration.CLASS_SKILLS)output.accept(SamuraiBookIntegration.scroll(parameters.holders(),skill));
   }).build());
  Visuals.register();
  TreeData.register();CombatData.register();WeaponData.register();ArmorData.register();
  WeaponPassives.register();Combat.register();TreeCombat.register();
  if(FabricLoader.getInstance().isModLoaded("skill_tree_rpgs")&&FabricLoader.getInstance().isModLoaded("puffish_skills"))ReworkIntegration.register();
  setup();
  CommandRegistrationCallback.EVENT.register((dispatcher,context,environment)->dispatcher.register(
   Commands.literal("samurai").requires(source->source.hasPermission(2)).then(Commands.literal("kit").executes(command->{
    var player=command.getSource().getPlayerOrException();
    player.getInventory().add(new ItemStack(PRACTICE));
    player.getInventory().add(SamuraiBookIntegration.book());
    KatanaVariants.ALL.forEach(item->player.getInventory().add(new ItemStack(item)));
    SamuraiArmor.SETS.values().forEach(set->set.forEach(item->player.getInventory().add(new ItemStack(item))));
    return 1;
   }))));
 }
 private void setup(){
  for(String s:SKILLS)SpellHandlers.registerCustomDelivery(id(s),(world,spell,caster,targets,context,pos)->caster instanceof ServerPlayer p&&Combat.cast(p,s,spell,context));
  SpellEvents.CASTING_ATTEMPT.PRE.register(args->{var key=args.spell().unwrapKey().orElseThrow().location();if(key.getNamespace().equals(ID)&&(!CombatCompat.melee(args.caster().getMainHandItem())||!args.caster().isAlive()||args.caster().isSpectator()||CombatCompat.attackDisabled(args.caster())))return SpellCast.Attempt.none();
   if(key.equals(id("parry"))&&!(args.caster().getMainHandItem().getItem() instanceof Katana))return SpellCast.Attempt.none();
   if(key.equals(id("parry"))&&!net.spell_engine.internals.container.SpellContainerSource.activeSpellsOf(args.caster()).stream().anyMatch(h->h.is(key)))return SpellCast.Attempt.none();return null;});
 }
 public static final Holder<MobEffect> TREE_DISCIPLINE=effect("tree_discipline",new TreeBuff());
 public static final Holder<MobEffect> TREE_FLOW=effect("tree_flow",new TreeBuff());
 public static final Holder<MobEffect> TREE_SUNRISE=effect("tree_sunrise",new TreeBuff());
 public static final Holder<MobEffect> TREE_LIGHT=effect("tree_light",new TreeBuff());
 public static final Holder<MobEffect> TREE_WIND=effect("tree_wind",new TreeBuff());
 public static final Holder<MobEffect> TREE_HEATED_BLADE=effect("tree_heated_blade",new TreeBuff());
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
  @Override public void appendHoverText(ItemStack s,Item.TooltipContext c,List<Component> lines,TooltipFlag f){if(s.is(PRACTICE))lines.add(Component.translatable("samurai.practice"));}
 }
}

