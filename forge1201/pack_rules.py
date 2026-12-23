"""
The rewrites for the engine designer's packed engine (content/pack/), kept apart from rules.py so that file does not grow.
Same form as rules.FILE_RULES, which takes these in: (file, pattern, replacement), each of which must match, and a
replacement is literal.

1.20.1 has no item components: the packed block's item keeps the design through the port's CarriedData (see
rules.py, a block entity's implicit components), and its loot table through CopyCarriedData. Its block registry is read
from BuiltInRegistries, as nothing hands registries to a save here.
"""

BASE = 'com/createengines/'
SHIM = 'com.createengines.forge.shim.'
PACK = BASE + 'content/pack/'

FILE_RULES = [
    (PACK + 'PackedDesign.java', r'var blocks = registries\.lookupOrThrow\(Registries\.BLOCK\);',
     'var blocks = net.minecraft.core.registries.BuiltInRegistries.BLOCK.asLookup();'),
    # loadWithComponents is load by now, with the registries still after the tag
    (PACK + 'PackedDesign.java', r'target\.load\(entry\.data\(\), template\.registryAccess\(\)\);', 'target.load(entry.data());'),
    (PACK + 'PackedEngineBlockEntity.java', r'readPacked\(packed, level\.registryAccess\(\)\);', 'readPacked(packed);'),
    (PACK + 'PackedDesign.java', r'target\.handleUpdateTag\(entry\.data\(\), template\.registryAccess\(\)\);',
     'target.handleUpdateTag(entry.data());'),
    # 1.20.1's playerWillDestroy returns nothing
    (PACK + 'PackedPartBlock.java', r'public BlockState playerWillDestroy\(', 'public void playerWillDestroy('),
    (PACK + 'PackedPartBlock.java', r'return super\.playerWillDestroy\(', 'super.playerWillDestroy('),
    (BASE + 'registry/CEBlockstates.java',
     r'(?s)\.apply\(net\.minecraft\.world\.level\.storage\.loot\.functions\.CopyComponentsFunction[^;]*?PACKED_DESIGN\.get\(\)\)\)',
     '.apply(' + SHIM + 'CopyCarriedData.builder())'),
    (BASE + 'gametest/PackedBlockGameTests.java', r'placed\.applyComponentsFromItemStack\(drops\.get\(0\)\);',
     'placed.applyImplicitComponents(new ' + SHIM + 'CarriedData(drops.get(0)));'),
]
