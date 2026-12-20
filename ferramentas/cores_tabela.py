from base import *
V,L,A,G,C,Z,R,K,M,S,P,W=('VERMELHO','LARANJA','AMARELO','VERDE','CIANO','AZUL','ROXO','ROSA','MARROM','CINZA','PRETO','BRANCO')
T={}
def p(cores,nomes):
    for n in nomes.split(): T[n]=cores
p([],"air cave_air void_air glass glass_pane light barrier structure_void tripwire")
# Madeira: prancha, tronco (topo+casca), casca, descascada
for m,(pr,lg,wd,ln) in {'oak':([M],[M],[M],'log'),'spruce':([M],[M],[M],'log'),'dark_oak':([M],[M],[M],'log'),'jungle':([M],[M],[M],'log'),'acacia':([L],[L,S],[S],'log'),'birch':([A],[W,A],[W],'log'),'cherry':([K],[K,M],[M],'log'),'pale_oak':([W],[W,S],[S],'log'),'mangrove':([V],[V,M],[M],'log'),'poplar':([S,M],[S,M],[M],'log'),'crimson':([R,K],[R,K],[R,V],'stem'),'warped':([C],[C],[C],'stem')}.items():
    w='wood' if ln=='log' else 'hyphae'
    T[m+'_planks']=pr;T[f'{m}_{ln}']=lg;T[f'{m}_{w}']=wd;T[f'stripped_{m}_{ln}']=pr;T[f'stripped_{m}_{w}']=pr
p([A],"bamboo_planks bamboo_mosaic stripped_bamboo_block"); p([G,A],"bamboo_block"); p([M],"petrified_oak_slab mangrove_roots muddy_mangrove_roots")
# Pedra
p([S],"stone andesite polished_andesite cobblestone stone_bricks cracked_stone_bricks chiseled_stone_bricks smooth_stone tuff polished_tuff chiseled_tuff tuff_bricks chiseled_tuff_bricks gravel suspicious_gravel clay bedrock mud")
p([S,G],"mossy_cobblestone mossy_stone_bricks"); p([M],"granite polished_granite dripstone_block pointed_dripstone"); p([W],"diorite polished_diorite calcite"); p([S,P],"basalt polished_basalt smooth_basalt")
p([P],"blackstone polished_blackstone polished_blackstone_bricks cracked_polished_blackstone_bricks chiseled_polished_blackstone obsidian coal_block netherite_block sculk sculk_vein sculk_catalyst sculk_shrieker dragon_egg end_portal end_gateway tinted_glass"); p([P,A],"gilded_blackstone"); p([R,P],"crying_obsidian respawn_anchor"); p([C,P],"sculk_sensor calibrated_sculk_sensor")
for o,c in dict(coal=P,iron=L,copper=L,gold=A,redstone=V,emerald=G,lapis=Z,diamond=C).items(): T[o+'_ore']=[S,c]; T['deepslate_'+o+'_ore']=[P,c] if c!=P else [P]
p([V,A],"nether_gold_ore"); p([V,W],"nether_quartz_ore")
# Terra e superfície
p([G],"grass_block moss_block melon slime_block cactus lily_pad dried_kelp_block sea_pickle end_portal_frame verdant_froglight glow_lichen"); p([M],"dirt coarse_dirt rooted_dirt podzol dirt_path farmland packed_mud mud_bricks soul_sand soul_soil leaf_litter hanging_roots dead_bush"); p([R],"mycelium"); p([V],"crimson_nylium netherrack nether_wart_block nether_wart"); p([C],"warped_nylium warped_wart_block")
p([A],"sand suspicious_sand sandstone chiseled_sandstone cut_sandstone smooth_sandstone end_stone end_stone_bricks glowstone sponge wet_sponge hay_block ochre_froglight gold_block raw_gold_block bell scaffolding torch candle"); p([L,V],"red_sand red_sandstone chiseled_red_sandstone cut_red_sandstone smooth_red_sandstone"); p([W],"snow snow_block powder_snow quartz_block chiseled_quartz_block quartz_pillar smooth_quartz quartz_bricks iron_block bone_block mushroom_stem cobweb cake end_rod iron_door iron_trapdoor"); p([Z],"ice packed_ice blue_ice frosted_ice water bubble_column lapis_block"); p([L],"lava")
p([V,P],"nether_bricks chiseled_nether_bricks cracked_nether_bricks enchanting_table"); p([V],"red_nether_bricks bricks tnt redstone_block cinnabar polished_cinnabar cinnabar_bricks chiseled_cinnabar red_mushroom_block red_shrub red_poplar_leaves"); p([L,V],"magma_block"); p([L],"shroomlight pumpkin carved_pumpkin jack_o_lantern honeycomb_block resin_block resin_bricks chiseled_resin_bricks resin_clump raw_copper_block fire shelf_mushroom orange_poplar_leaves creaking_heart"); p([L,A],"honey_block"); p([A,L],"yellow_poplar_leaves bee_nest"); p([L,M],"terracotta raw_iron_block decorated_pot")
p([C],"diamond_block beacon prismarine prismarine_bricks soul_fire"); p([C,G],"dark_prismarine"); p([W,C],"sea_lantern"); p([G],"emerald_block"); p([R],"amethyst_block budding_amethyst amethyst_cluster large_amethyst_bud medium_amethyst_bud small_amethyst_bud chorus_plant chorus_flower nether_portal shulker_box"); p([R,K],"purpur_block purpur_pillar"); p([K],"pearlescent_froglight")
p([A],"sulfur polished_sulfur sulfur_bricks chiseled_sulfur sulfur_spike potent_sulfur"); p([V,M],"sniffer_egg"); p([W,A],"turtle_egg"); p([V,W],"target")
# Cobre
for q,c in {'':[L],'exposed_':[M,L],'weathered_':[G,C],'oxidized_':[C,G]}.items():
    for n in "copper_block copper cut_copper chiseled_copper copper_grate copper_bulb copper_door copper_trapdoor copper_bars copper_chain copper_lantern copper_chest copper_golem_statue lightning_rod cut_copper_slab cut_copper_stairs".split(): T[q+n]=c
p([G],"copper_torch copper_wall_torch")
# Terracota: vale a textura e vale o nome
for n,c in dict(white=[W,K],orange=[L],magenta=[K,R],light_blue=[R,Z],yellow=[A,L],lime=[G],pink=[K,V],gray=[M,S],light_gray=[M,S],cyan=[S,C],purple=[R,K],blue=[R,Z],brown=[M],green=[G],red=[V],black=[P]).items(): T[n+'_terracotta']=c
# Plantas: cor da pétala
p([G],"oak_leaves spruce_leaves birch_leaves jungle_leaves acacia_leaves dark_oak_leaves mangrove_leaves azalea_leaves azalea oak_sapling spruce_sapling birch_sapling jungle_sapling acacia_sapling dark_oak_sapling mangrove_propagule bamboo bamboo_sapling short_grass tall_grass fern large_fern bush vine sugar_cane big_dripleaf big_dripleaf_stem small_dripleaf potatoes torchflower_crop pitcher_crop melon_stem pumpkin_stem attached_melon_stem attached_pumpkin_stem cave_vines cave_vines_plant firefly_bush")
p([G,K],"flowering_azalea flowering_azalea_leaves"); p([G,Z],"seagrass tall_seagrass kelp kelp_plant"); p([G,A],"wheat"); p([G,L],"carrots"); p([G,V],"beetroots sweet_berry_bush"); p([M,G],"cocoa"); p([S],"pale_oak_leaves pale_oak_sapling pale_moss_block pale_moss_carpet pale_hanging_moss closed_eyeblossom")
p([K],"cherry_leaves cherry_sapling pink_petals cactus_flower spore_blossom peony pink_tulip"); p([A],"dandelion sunflower wildflowers short_dry_grass tall_dry_grass"); p([A,L],"golden_dandelion"); p([L],"torchflower orange_tulip open_eyeblossom poplar_sapling"); p([V],"poppy red_tulip rose_bush red_mushroom crimson_fungus crimson_roots weeping_vines weeping_vines_plant"); p([Z,C],"blue_orchid pitcher_plant"); p([Z],"cornflower"); p([R,K],"allium lilac"); p([W],"azure_bluet white_tulip oxeye_daisy lily_of_the_valley"); p([P],"wither_rose"); p([M],"brown_mushroom brown_mushroom_block frogspawn"); p([C],"warped_fungus warped_roots nether_sprouts twisting_vines twisting_vines_plant")
for n,c in dict(tube=[Z],brain=[K],bubble=[R,K],fire=[V],horn=[A]).items():
    for f in "coral coral_block coral_fan coral_wall_fan".split(): T[f'{n}_{f}']=c; T[f'dead_{n}_{f}']=[S]
# Utilidades
p([M],"crafting_table chest barrel beehive bookshelf chiseled_bookshelf cartography_table composter lectern loom jukebox note_block daylight_detector ladder conduit flower_pot player_head player_wall_head"); p([M,V],"trapped_chest"); p([M,A],"fletching_table"); p([P,M],"smithing_table"); p([S],"furnace blast_furnace smoker dispenser dropper observer hopper cauldron water_cauldron lava_cauldron powder_snow_cauldron anvil chipped_anvil damaged_anvil grindstone stonecutter lodestone heavy_core crafter spawner trial_spawner vault brewing_stand iron_bars iron_chain lantern dried_ghast skeleton_skull skeleton_wall_skull test_instance_block test_block"); p([S,M],"piston piston_head moving_piston lever tripwire_hook rail"); p([S,G],"sticky_piston"); p([A],"straw_bed"); p([M],"ancient_debris"); p([P],"ender_chest reinforced_deepslate wither_skeleton_skull wither_skeleton_wall_skull dragon_head dragon_wall_head jigsaw"); p([G],"zombie_head zombie_wall_head creeper_head creeper_wall_head chain_command_block"); p([K],"piglin_head piglin_wall_head"); p([R],"structure_block repeating_command_block"); p([L],"command_block")
p([V],"redstone_wire redstone_torch redstone_wall_torch"); p([V,M],"redstone_lamp activator_rail"); p([V,S],"repeater comparator detector_rail"); p([A,V],"powered_rail"); p([A],"wall_torch light_weighted_pressure_plate"); p([W],"heavy_weighted_pressure_plate"); p([C],"soul_torch soul_wall_torch"); p([C,S],"soul_lantern"); p([M,L],"campfire"); p([M,C],"soul_campfire"); p([W,A],"candle_cake")
TINTA=dict(white=[W],light_gray=[S],gray=[S],black=[P],brown=[M],red=[V],orange=[L],yellow=[A],lime=[G],green=[G],cyan=[C],light_blue=[Z],blue=[Z],purple=[R],magenta=[K,R],pink=[K])
FORMAS=['wall_hanging_sign','hanging_sign','wall_sign','sign','fence_gate','fence','pressure_plate','trapdoor','door','button','stairs','slab','wall','shelf']
def acha(n):
    if n in T: return T[n]
    for q in ('waxed_','infested_','potted_'):
        if n.startswith(q): return acha(n[len(q):].removesuffix('_bush') if n.endswith('azalea_bush') else n[len(q):])
    if 'deepslate' in n: return [P]
    for t in sorted(TINTA,key=len,reverse=True):
        if n.startswith(t+'_') and re.fullmatch(r'(wool|concrete|concrete_powder|carpet|bed|banner|wall_banner|candle|candle_cake|stained_glass|stained_glass_pane|shulker_box|glazed_terracotta)(_(slab|stairs|wall))?',n[len(t)+1:]): return TINTA[t]
    if n=='moss_carpet': return [G]
    for f in FORMAS:
        if n.endswith('_'+f):
            b=n[:-len(f)-1]
            for x in (b+'_planks',b+'s',b+'_block',b):
                if x in T or 'deepslate' in x: return acha(x)
                r=acha(x)
                if r is not None: return r
    return None
if __name__=='__main__':
    reg=[l.split('|')[0] for l in open('/tmp/cores.txt')]
    falta=[n for n in reg if acha(n) is None]; print('SEM REGRA',falta)
    for n in reg:
        a=acha(n) or []
        for w,c in dict(red=V,redstone=V,orange=L,yellow=A,gold=A,green=G,lime=G,cyan=C,blue=Z,purple=R,pink=K,brown=M,gray=S,black=P,white=W).items():
            if w in n.split('_') and c not in a: print('NOME SEM COR',n,a)
    print('REGRA SEM BLOCO',[n for n in T if n not in reg and n not in B])
    # a textura discorda da regra?
    dis=[]
    for n in reg:
        c,m=auto(n) if n in B else (None,None); a=acha(n)
        if c and a is not None and c not in a and not n.startswith('potted_'): dis.append(f"{n}={'/'.join(a)}≠{c}")
    print('DISCORDA',len(dis),'; '.join(dis))
    import os
    out=collections.OrderedDict((c,[]) for c in (V,L,A,G,C,Z,R,K,M,S,P,W,'SEM_COR'))
    for n in reg:
        a=acha(n)
        for c in a or ['SEM_COR']: out[c].append(n)
    d='/home/claude/roleta-do-caos/src/main/resources/roletadocaos'; os.makedirs(d,exist_ok=True)
    open(d+'/cores_dos_blocos.json','w').write('{\n'+',\n'.join(f'\t"{k}": [\n'+',\n'.join(f'\t\t"{n}"' for n in v)+'\n\t]' for k,v in out.items())+'\n}\n')
    print({k:len(v) for k,v in out.items()})
