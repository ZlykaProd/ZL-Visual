"""Build the official-name clients using a Java 25 JDK and local compile-only inputs."""
import sys, subprocess, shutil, json, os, re, zipfile
from pathlib import Path
src=Path(__file__).resolve().parent
main=src.parent/'src/main'
base=main/'java/ru/zlyka/visuals'
assets=main/'resources/assets/zlvisuals'
deps=Path(sys.argv[1]).resolve()
targets = {
    'fabric-26.2': ('262.jar', 'lib262', '0.161.2'),
    'fabric-26.3': ('26.jar', 'lib', '0.170.0'),
    'forge-1.21.11': ('mapped.jar', 'lib', None),
}
for target in sys.argv[2:] or targets:
    game, libdir, api = targets[target]
    loader, mc = target.split('-', 1)
    forge = loader == 'forge'
    legacy = mc != '26.3'
    version='1.7.1-preview.1'
    tmp=src/'build'/target
    if tmp.exists():shutil.rmtree(tmp)
    tmp.mkdir(parents=True)
    classes=tmp/'classes'
    classes.mkdir()
    def write(name,s):
        exclude = ('// MC263' if legacy else '// PRE263', '// FABRIC' if forge else '// FORGE')
        s='\n'.join(l for l in s.splitlines() if not l.endswith(exclude))
        if legacy:
            s=s.replace('pose.rotate(', 'pose.mulPose(')
            s=s.replace('FirstPersonHandsAndItemsRenderer','ItemInHandRenderer')
        if mc == '26.2':
            s=s.replace('FABRIC    /    26.3', 'FABRIC    /    26.2')
            # GLFW keys differ from SDL scancodes. Preserve both when profiles share a folder.
            s=s.replace('"key."','"key.glfw."')
        if forge:
            for a,b in [
                ('GuiGraphicsExtractor','GuiGraphics'),('extractRenderState','render'),
                ('extractCrosshair','renderCrosshair'),('extractBackground','renderBackground'),
                ('extractWidgetRenderState','renderWidget'),('g.text(','g.drawString('),
                ('g.item(','g.renderItem('),('c.gui.screen()','c.screen'),('c.gui.setScreen(','c.setScreen('),
                ('c.gui.hud.isHidden()','c.options.hideGui'),('c.gui.hud.getChat().addClientSystemMessage','c.gui.getChat().addMessage'),
                ('net.minecraft.client.gui.Hud.class','net.minecraft.client.gui.Gui.class'),
                ('renderer.state.level.','renderer.state.'),('renderer/state/level/','renderer/state/'),
                ('mainCamera()','getMainCamera()'),
                ('submitArmWithItem','renderArmWithItem'),('FABRIC    /    26.3','FORGE    /    1.21.11')]:
                s=s.replace(a,b)
        (tmp/name).write_text(s.replace('SKY_EXTRACT','extractRenderState')+'\n',encoding='utf8')
    for f in src.glob('*.java'):write(f.name,f.read_text())
    write('Themes.java',(base/'Themes.java').read_text())
    face=(base/'Face.java').read_text()
    for a,b in [('client.gl','client.renderer'),('DrawContext','GuiGraphicsExtractor'),('util.Identifier','resources.Identifier'),('Identifier.of','Identifier.fromNamespaceAndPath'),('Ink.font().getWidth','net.minecraft.client.Minecraft.getInstance().font.width'),('Ink.font()','net.minecraft.client.Minecraft.getInstance().font'),('getMatrices()','pose()'),('drawText(','text('),('drawTexture(','blit('),('Ink.rect','Port.rect'),('Lobby.hd()', 'Port.hd()')]:
        face=face.replace(a,b)
    write('Face.java',face)
    audio=(base/'HitAudio.java').read_text()
    audio=audio[:audio.index('  static void folder()')]+audio[audio.index('  static AudioInputStream open'):]
    audio=audio[:audio.index('      if (slot)')]+audio[audio.index('      return slot ? "Загружен'):]
    audio=audio.replace('import net.fabricmc.loader.api.FabricLoader;','').replace('FabricLoader.getInstance().getConfigDir()', 'Path.of("config")').replace('MinecraftClient','Minecraft').replace('import net.minecraft.sound.SoundCategory;', 'import net.minecraft.sounds.SoundSource;').replace('SoundCategory.', 'SoundSource.').replace('getSoundVolume(', 'getSoundSourceVolume(').replace('ZL.note','Port.note')
    write('HitAudio.java',audio)
    cp=os.pathsep.join(str(deps/j) for j in [game,libdir+'/*']+(['fml.jar'] if forge else []))
    subprocess.run(['javac','--release','21' if forge else '25','-encoding','UTF-8','-proc:none','-d',str(classes),'-cp',cp,*map(str,tmp.glob('*.java'))],check=True)
    mixins=re.findall(r'abstract class (\w+Fx)', (tmp/'Hooks.java').read_text())
    (classes/'zlports.mixins.json').write_text(json.dumps(dict(required=True,package='ru.zlyka.visuals.hooks',minVersion='0.8',compatibilityLevel='JAVA_21',client=mixins,injectors=dict(defaultRequire=1))))
    art=classes/'assets/zlvisuals'
    art.mkdir(parents=True)
    for f in assets.iterdir():
        if f.is_file():shutil.copyfile(f,art/f.name)
    if forge:
        meta=classes/'META-INF'
        meta.mkdir()
        (meta/'MANIFEST.MF').write_bytes(b'Manifest-Version: 1.0\r\nMixinConfigs: zlports.mixins.json\r\n\r\n')
        (meta/'mods.toml').write_text((src/'mods.toml').read_text())
        (classes/'pack.mcmeta').write_text(json.dumps({'pack':{'description':'ZL Visuals','min_format':[75,0],'max_format':[75,0]}}))
    else:
        (classes/'fabric.mod.json').write_text(json.dumps(dict(schemaVersion=1,id='zlvisuals',name='ZL Visuals',version=version,environment='client',icon='assets/zlvisuals/icon.png',mixins=['zlports.mixins.json'],depends={'fabricloader':'>=0.20.1','fabric-api':'>='+api,'minecraft':mc,'java':'>=25'})))
    out=src/'build'/f'ZL-Visuals-{version}-{target}.jar'
    with zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED) as z:
        for p in sorted(classes.rglob('*')):
            if p.is_file():z.write(p,p.relative_to(classes))
    print(out)
    shutil.copyfile(src/'Verify.java.src', tmp/'Verify.java')
    subprocess.run(['javac','-proc:none','-cp',cp,str(tmp/'Verify.java')],check=True)
    subprocess.run(['java','-cp',cp+os.pathsep+str(tmp),'Verify',str(deps/game),str(out)],check=True)

# Optional user-selected pack. Do not silently override installed resource packs.
lite = main/'resources/resourcepacks/lite'
with zipfile.ZipFile(src/'build'/'ZL-Lite-8x.zip','w',zipfile.ZIP_DEFLATED) as z:
    info = json.loads((lite/'pack.mcmeta').read_text(encoding="utf-8"))
    info["pack"]["max_format"]=[97,1]
    z.writestr('pack.mcmeta',json.dumps(info))
    z.write(assets/'icon.png','pack.png')
    for f in sorted(lite.rglob('*.png')):
        z.write(f,f.relative_to(lite))
