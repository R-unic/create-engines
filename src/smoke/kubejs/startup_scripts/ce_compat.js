// The KubeJS compatibility runs' startup script (1.21.1 only): parts of a script's own. CompatScriptContentGameTests builds
// an engine with them and the client audit checks their models.
StartupEvents.registry('block', event => {
  event.create('kubejs:ce_compat_cylinder', 'create_engines:cylinder')
    .partEffect({ inertia: 3 })
    .textures({ frame: 'minecraft:block/copper_block' })
  event.create('kubejs:ce_compat_head', 'create_engines:cylinder_head')
    .partEffect('kubejs:ce_compat_cylinder')
  event.create('kubejs:ce_compat_flywheel', 'create_engines:flywheel')
    .inertia(0.6, 2.0)

  // Left without numbers here: the server script's data event gives them theirs
  event.create('kubejs:ce_compat_bare_cylinder', 'create_engines:cylinder')
  event.create('kubejs:ce_compat_bare_flywheel', 'create_engines:flywheel')
})
