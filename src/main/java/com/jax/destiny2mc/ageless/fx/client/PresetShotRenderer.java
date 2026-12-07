package com.jax.destiny2mc.ageless.fx.client;import com.jax.destiny2mc.ageless.fx.*;import com.jax.destiny2mc.ageless.fx.client.studio.*;import static java.lang.Math.*;import static com.jax.destiny2mc.ageless.fx.EffectProfile.*;import static com.jax.destiny2mc.ageless.fx.GunFxArchetype.*;import static com.jax.destiny2mc.ageless.fx.client.Curve.TAU;import static com.jax.destiny2mc.ageless.fx.client.Curve.*;import static com.jax.destiny2mc.ageless.fx.client.FxTextures.*;import static com.jax.destiny2mc.ageless.fx.client.VolumetricMeshes.*;import net.minecraft.resources.ResourceLocation;import net.minecraft.util.Mth;import net.minecraft.world.phys.Vec3;import net.neoforged.api.distmarker.*;@OnlyIn(Dist.CLIENT)public final class PresetShotRenderer{private static final int[]q={0xFF4D6D,0xFFB703,0x52F296,0x38D9FF,0xB565FF,0xFF6EC7};private static FxRenderTypes.Batcher zb;private static FxPresetSpec zs;private static EffectProfile zp;private static Vec3 aa,zce;private static Basis db;private static double zt,ze,zr,zi;private static boolean zsu;private static int cp,zsd;private static final Vec3 UP=v(0,1,0),UX=v(1,0,0),UZ=v(0,0,1);private static final Basis ID=Basis.IDENTITY;private PresetShotRenderer(){}private static Vec3 v(double x,double y,double z){return new Vec3(x,y,z);}private static double ec(double t){return easeOutCubic(t);}private static double ha(int s,int k){return hash01(s,k);}private static double sh(int s,int k){return signedHash(s,k);}private static Basis be(double x,double y,double z){return Basis.fromEulerYXZ((float)x,(float)y,(float)z);}private static void rbc(Vec3 dx,Vec3 dy,double dg,double dh,int ey,double di,int ez,double dj){rb(dx,dy,dg,dh,0,1,1,ey,di,ez,dj);}private static void rb(Vec3 dx,Vec3 dy,double dg,double dh,double dk,double dl,int bd,int ey,double di,int ez,double dj){zb.ribbonSegment(trb,true,dx,dy,dg,dh,(float)dk,(float)dl,bd,ey,(int)di,ez,(int)dj);}private static void ix(Vec3 dx,Vec3 dy,double dg,double dh,double dk,double dl,int bd,int ey,double di,int ez,double dj){zb.ribbonSegment(trb,false,dx,dy,dg,dh,(float)dk,(float)dl,bd,ey,(int)di,ez,(int)dj);}private static void fb(Flipbook f,boolean ad,Vec3 p,double sz,double r,int fr,int c,double a){zb.flipbookBillboard(f,ad,p,sz,r,fr,c,(int)a);}private static void sb(Flipbook f,boolean ad,Vec3 p,Vec3 d,double l,double w,int fr,int c,double a){zb.stretchedBillboard(f,ad,p,d,l,w,fr,c,(int)a);}private static void ps(ResourceLocation t,boolean ad,Vec3 p,Vec3 x,Vec3 y,double r,int c,double a){zb.planarSprite(t,ad,p,x,y,r,c,(int)a);}private static void wqd(ResourceLocation t,boolean ad,Vec3 dx,Vec3 dy,Vec3 jk,Vec3 jl,double dk,double jm,double dl,double jn,int kp,double a,double cf,double rb,boolean st){zb.quad3D(t,ad,dx,dy,jk,jl,(float)dk,(float)jm,(float)dl,(float)jn,kp,(int)a,(float)cf,(float)rb,st);}private static void ae(ResourceLocation t,boolean ad,Vec3 c,double r,Basis b,int ls,int ns,double uo,double vo,double ut,double vt,int kp,double a,double cf,double rb,boolean st){vsp(zb,t,ad,c,r,b,ls,ns,uo,vo,ut,vt,kp,a,cf,rb,st);}private static void gi(ResourceLocation t,boolean ad,Vec3 c,double r,double hr,double sp,int ls,int ns,double uo,double vo,double ut,double vt,int bf,int bg,double a,boolean dr,double rw){vhd(zb,t,ad,c,r,hr,sp,ls,ns,uo,vo,ut,vt,bf,bg,a,dr,rw);}private static void cq(ResourceLocation t,boolean ad,Vec3 c,Vec3 ax,double h,double rb,double rt,double w,int hb,int sg,double sp,double tw,double vo,int bf,int bg,double a){vcf(zb,t,ad,c,ax,h,rb,rt,w,hb,sg,sp,tw,vo,bf,bg,a);}private static void eq(ResourceLocation t,boolean ad,Vec3 c,Vec3 x,Vec3 y,Vec3 n,double r,double th,int sg,double uo,int bf,int bg,double a,boolean rf){vfd(zb,t,ad,c,x,y,n,r,th,sg,uo,bf,bg,a,rf);}private static void dn(ResourceLocation t,boolean ad,Vec3 c,Basis b,double ir,double or,double hh,int sg,double sp,boolean bl,int bf,int bg,double a){vrr(zb,t,ad,c,b,ir,or,hh,sg,sp,bl,bf,bg,a);}private static void dp(Vec3 c,Vec3 ax,double l,double r,double sp,boolean de,int gn,int bf,int bg,double a){vcs(zb,c,ax,l,r,sp,de,gn,bf,bg,a);}private static void jo(Vec3 c,Vec3 ax,double l,double bw,double sp,int gn,int bf,int bg,double a){vtk(zb,c,ax,l,bw,sp,gn,bf,bg,a);}private static void kq(Vec3 c,Basis b,double sp,double sc,int bf,int bg,double a){vwh(zb,c,b,sp,sc,bf,bg,a);}private static void kr(Vec3 c,Vec3 fc,double hs,double h,double sg,double uo,int bf,int bg,double a,double fw){vfw(zb,c,fc,hs,h,sg,uo,bf,bg,a,fw);}public static void renderPresetOneShot(FxRenderTypes.Batcher hy,GunFxArchetype ej,FxPresetSpec an,EffectProfile ah,Vec3 dz,Vec3 iy,Basis dm,double er,double br,float as,float aq,boolean ea,int hz,int cd){zb=hy;if(zb.full()){return;}configureStyle(FxPresetStore.effectiveStyle(an),an.innerDepthLayers);float ce=aq*an.tracerOpacity;zs=an;zp=ah;aa=dz;zce=iy;db=dm;zt=er;ze=br;zr=as;zi=ce;zsu=ea;cp=hz;zsd=cd;switch(ej){case PAYLOAD_MICRO_POP,ORDNANCE_EXPLOSION->dq(ej==ORDNANCE_EXPLOSION,an,ah,dz,er,br,as,ce,cd);case ABILITY_SOLAR_SUN->dc();case ABILITY_HEALING_ORB->cr();case ABILITY_VOID_VORTEX->ap(an,ah,dz,er,br,as,ce,cd);case ABILITY_PRISMATIC_SINGULARITY->au();case ABILITY_PULSE_SPHERE->bs();case ABILITY_BLAST_SPHERE->aw();case ABILITY_SNOW_GLOBE->bx();case ABILITY_DUSKFIELD_DOME->by();case ABILITY_HAILFIRE_CYCLONE->bn();case ABILITY_STRAND_BOLA->bh();case ABILITY_SANCTUARY_WELL->bz();case ABILITY_HARDLIGHT_WALL->ay();case ABILITY_HOPLITE_PHALANX->av();case ABILITY_TESLA_GYRO->cw();case ABILITY_WATER_MAELSTROM->ao();case ABILITY_CRYSTAL_GEODE->at();case ABILITY_INKWELL_EFFIGY->ca();case ABILITY_HELLFIRE_BRIMSTONE->bj();case ABILITY_SENTIENT_VORTEX->bk();case ABILITY_CLEAVE_WAVE->cb();case ABILITY_JAVELIN->az();case ABILITY_SLIPSTREAM->ba();case ABILITY_DAWN_SANCTUARY->renderDawnSanctuary();case ABILITY_VOID_AEGIS->renderVoidAegis();case ABILITY_ORBITING_SOUL->renderOrbitingSoul();case ABILITY_STRAND_DERVISH->renderStrandDervish();case ABILITY_ARC_METEOR->renderArcMeteor();case ABILITY_PRISM_LASER->renderPrismLaser();case ABILITY_DAGGER_RING->renderDaggerRing();case ABILITY_NOCTUA_TOME->renderNoctuaTome();case ABILITY_EIDOLON_MACABRE->renderEidolonMacabre();case ABILITY_SPORE_MIASMA->renderSporeMiasma();case ABILITY_REDLINE_RUSH->renderRedlineRush();case ABILITY_ANTIMATTER_WORMHOLE->renderAntimatterWormhole();case TACTICAL_RING->cs();case WARP_BLINK->ds();default->bb();}}private static void bb(){Vec3 gj=zce.subtract(aa);double ac=gj.length();if(ac<.04){return;}double scale=zs.globalScale;int aj=zs.shadeColor(zp),m=zs.bodyColor(zp),g=zs.coreColor(zp),jp=zs.resolveRibbonBand(zp);if(!zsu&&zs.muzzleSize>.004f&&ze<2.4){double mt=ze/2.4;int go=(int)round(235*(1-mt)*min(1f,zi*1.15f)),gp=min(3,(int)(mt*4));double ii=zs.muzzleSize*scale*(.85+.40*mt),jq=sh(zsd,3)*PI;fb(tmz,false,aa,ii*1.10,jq,gp,m,(int)(go*.82));fb(tmz,true,aa,ii*.80,jq,gp,g,go);}double eb=ze*.05;double bo;double cg;boolean cu;if(zs.packetLengthMeters>.05f){double gq=min(ac,zs.packetLengthMeters*scale),fa=eb*max(12,zs.propagationSpeedMps);bo=min(ac,max(.95,gq*.26)+fa);cg=max(0,fa-gq*.88);cu=bo>=ac*.90;}else{bo=ac;cg=0;cu=true;}double gr=pow(1-zt,.72);int ai=(int)round(250*clamp(gr*zi,0,1));if(bo-cg>.03&&ai>=5&&!zb.full()){double iz=cg/ac,jr=bo/ac;Vec3 fd=aa.lerp(zce,iz),fe=aa.lerp(zce,jr);double dd=bo-cg;int fl=(zs.secondaryWaveMode==2||zp.isJaggedArc())?clamp((int)ceil(dd/.85),2,16):clamp((int)ceil(dd/2.8),1,8);double fq=zs.ribbonHalfWidth*scale*(.68+.42*gr),dt=(-ze*.45*zs.scrollSpeed);Vec3 fm=fd;for(int i=1;i<=fl&&!zb.full();i++){double gs=(double)(i-1)/fl,gt=(double)i/fl;Vec3 gu=fd.lerp(fe,gt);if((zs.secondaryWaveMode==2||zp.isJaggedArc())&&i<fl){double j=.042*scale;gu=gu.add(db.right().scale(sh(zsd,i*2)*j)).add(db.up().scale(sh(zsd,i*2+1)*j));}double dg=fq*Mth.lerp(gs,zs.packetLengthMeters>.05f?.58:.82,zs.endWidthFlare),dh=fq*Mth.lerp(gt,zs.packetLengthMeters>.05f?.58:.82,zs.endWidthFlare);int di=zs.packetLengthMeters>.05f?(int)(ai*(.58+.42*gs)):ai,dj=ai;double dk=dt+(gs*dd/1.25),dl=dt+(gt*dd/1.25);int fs=zp==TAKEN?aj:m;ix(fm,gu,dg*1.28,dh*1.28,dk,dl,jp,fs,(int)(di*.84),fs,(int)(dj*.88));rb(fm,gu,dg*.70,dh*.70,dk,dl,jp,g,di,g,dj);fm=gu;}if(zs.boltHeadSize>.005f&&!zb.full()){double ij=zs.boltHeadSize*scale*(.85+.15*gr);int ff=(int)((ze*2+(zsd&3))%4),gv=zp==TAKEN?aj:m;fb(ORB,false,fe,ij*1.15,ze*.5,ff,gv,min(252,ai+15));fb(ORB,true,fe,ij*.85,-ze*.7,ff,g,min(254,ai+25));}if(zs.secondaryWaveMode==1&&!zb.full()){int ik=clamp((int)ceil(dd/1.1),3,20);double amp=zs.helixAmplitude*scale*gr;Vec3 il=fd;for(int i=1;i<=ik&&!zb.full();i++){double hf=(double)i/ik,im=hf*dd*2.4-ze*.65,fk=sin(hf*PI);Vec3 hp=fd.lerp(fe,hf).add(db.right().scale(cos(im)*amp*fk)).add(db.up().scale(sin(im)*amp*fk));rb(il,hp,fq*.48,fq*.48,dt+i*.3f,dt+(i+1)*.3f,3,m,(int)(ai*.72),g,(int)(ai*.78));il=hp;}}if(zs.streamPuffs>0&&!zb.full()){int in=min(10,zs.streamPuffs);for(int i=0;i<in&&!zb.full();i++){double mf=(i+.5)/in;Vec3 mp=fd.lerp(fe,mf).add(db.right().scale(sh(zsd,40+i)*.07*scale)).add(db.up().scale(sh(zsd,60+i)*.07*scale));int ed=(int)((ze+i)%4);fb(ORB,true,mp,zs.streamPuffSize*scale*gr,ze*.3,ed,g,(int)(ai*.85));}}}if(cu&&!zb.full()){double bp=zs.packetLengthMeters>.05f?clamp((eb-(ac*.85/max(12,zs.propagationSpeedMps)))/max(.08,zs.lifetimeTicks*.045),0,1):zt;if(bp<1){int ch=(int)round(235*(1-bp)*min(1f,zi*1.15f));if(zs.impactRingSize>.005f){double r=zs.impactRingSize*scale*(.28+.72*ec(bp));ps(tsw,false,zce,db.right(),db.up(),r,m,(int)(ch*.78));ps(tsw,true,zce,db.right(),db.up(),r*.94,g,(int)(ch*.82));}for(int i=0;i<zs.impactSparks&&!zb.full();i++){Vec3 gw=db.forward().scale(-1).add(db.right().scale(sh(zsd,100+i*2)*.92)).add(db.up().scale(sh(zsd,101+i*2)*.92)).normalize();double spd=(.20+.52*ha(zsd,150+i))*scale;Vec3 du=zce.add(gw.scale(ec(bp)*spd)).add(0,-.18*bp*bp,0);double sz=zs.sparkSize*scale*(1-bp*.45);int ed=min(5,(int)(bp*6));if(zs.stretchSparks){sb(tsp,true,du,gw,sz*2,sz*.52,ed,g,ch);}else{fb(tsp,true,du,sz,bp*2,ed,g,ch);}}for(int i=0;i<zs.smokeCount&&!zb.full();i++){Vec3 js=zce.add(db.forward().scale(-.08)).add(sh(zsd,200+i)*.12*scale,bp*.24*scale,sh(zsd,220+i)*.12*scale);int ia=min(7,(int)(bp*8));fb(tsm,false,js,(.08+bp*.12)*scale,bp,ia,aj,(int)(ch*.48));}}}}private static void dq(boolean eh,FxPresetSpec an,EffectProfile ah,Vec3 bi,double t,double af,double as,double aq,int cd){double ak=max(.35,as)*an.globalScale;int aj=an.shadeColor(ah),m=an.bodyColor(ah),g=an.coreColor(ah),e=(int)round(240*pow(1-t,.78)*aq);if(e<6)return;if(eh&&t<.65){double st=t/.65,ib=ak*(.28+.62*ec(st));int ja=(int)round(225*(1-st)*aq);Basis b=be(.25f,(af*.15),.15f);ae(tpl,true,bi.add(0,.25,0),ib,b,4,8,(af*.08),0f,1.5f,1.2f,g,ja,.55f,.85f,true);}if(t<.28&&an.muzzleSize>.01f){double ft=t/.28,jt=an.muzzleSize*ak*(.75+1.05*ft);fb(tmz,true,bi,jt,cd&7,min(3,(int)(ft*4)),g,(int)(230*(1-ft)));}if(an.impactRingSize>.01f){double gx=ak*an.impactRingSize*(.20+.85*ec(t));ps(tsw,false,bi.add(0,.06,0),UX,UZ,gx/.84,m,(int)(e*.82));ps(tsw,true,bi.add(0,.06,0),UX,UZ,(gx/.84)*.96,g,(int)(e*.78));if(an.secondTiltedRing){Basis gy=be(.52f,(cd&0xff)*.024f+t*.4f,.25f);double ju=gx*.82;ps(tsw,true,bi.add(0,.18,0),gy.right(),gy.forward(),ju/.84,g,(int)(e*.72));}}for(int i=0;i<an.streamPuffs&&!zb.full();i++){Vec3 bm=sampleSphere(cd,i*3);double cx=ec(t)*ak*(.28+.50*ha(cd,i*3+1));Vec3 du=bi.add(bm.scale(cx)).add(0,t*.25*ak,0);double sz=an.streamPuffSize*ak*(.65+.55*sin(t*PI));int ed=min(7,(int)(t*8));fb(tex,false,du,sz*1.08,i+t,ed,m,(int)(e*.85));if(t<.65){fb(tex,true,du,sz*.76,-i-t,ed,g,(int)(e*(1-t/.65)));}}for(int i=0;i<an.impactSparks&&!zb.full();i++){Vec3 bm=sampleSphere(cd+77,i*2);bm=v(bm.x,abs(bm.y)*.85+.15,bm.z).normalize();double cx=ec(t)*ak*(.55+.85*ha(cd,300+i));Vec3 du=bi.add(bm.scale(cx)).add(0,-.55*t*t*ak,0);double sz=an.sparkSize*max(.7,min(1.6,ak));sb(tsp,true,du,bm,sz*2.2,sz*.52,min(5,(int)(t*6)),g,e);}for(int i=0;i<an.shardCount&&!zb.full();i++){Vec3 bm=sampleSphere(cd+199,i*2),du=bi.add(bm.scale(ec(t)*ak*.88)).add(0,-.45*t*t*ak,0);fb(tsh,false,du,.11*max(.8,ak),t*4.5+i,i%4,m,e);}for(int i=0;i<an.smokeCount&&t>.15&&!zb.full();i++){double st=(t-.15)/.85;Vec3 bm=sampleSphere(cd+311,i*2),du=bi.add(bm.x*ak*.45,.18+st*.65*ak,bm.z*ak*.45);fb(tsm,false,du,(.20+st*.24)*ak,st+i,min(7,(int)(st*8)),aj,(int)(155*(1-st)*aq));}}private static void dc(){double s=zs.globalScale,r=max(1.4,zr)*s,o=ec(min(1,ze/5)),fk=envelope(zt,.08,.22);int e=(int)round(245*fk*zi);if(e<6)return;int m=zs.bodyColor(zp),g=zs.coreColor(zp);Vec3 bc=aa.add(0,.88+.06*sin(ze*.35),0);Basis gz=be(.18f,(ze*.14),.10f),hc=be(-.22f,(-ze*.09),.24f);double io=1+.07*sin(ze*.55);ae(tpl,true,bc,.46*s*o*io,gz,5,8,(ze*.08),0f,1.5f,1f,g,min(255,e+10),.92f,.35f,false);ae(tpl,false,bc,.78*s*o*io,hc,6,10,(-ze*.06),(ze*.05),2f,1.5f,m,(int)(e*.88),.72f,.55f,false);ae(tpl,true,bc,.84*s*o,hc,5,10,(ze*.07),(-ze*.04),2f,1.5f,g,(int)(e*.58),.35f,.95f,false);eq(tpl,false,aa.add(0,.06,0),UX,UZ,UP,r*.68*o,.02,10,(ze*.03),m,g,(int)(e*.65),true);for(int b=0;b<4&&!zb.full();b++){double bt=((ze*.055)+b*.25)%1,ag=b*(TAU/4)+sh(zsd,b)*.5+floor((ze*.055)+b*.25)*1.1,ek=r*(.48+.42*ha(zsd,b+20));Vec3 fu=bc,fv=bc;for(int fn=1;fn<=3;fn++){double st=max(0,bt-(3-fn)*.08),px=cos(ag)*ek*st,pz=sin(ag)*ek*st,py=1.05*st-1.85*st*st;Vec3 ks=bc.add(px,py,pz);rb(fu,ks,.045*s,.065*s,0f,.6f,1,m,(int)(e*.65),g,e);fu=ks;fv=ks;}ae(tpl,true,fv,.14*s,gz,3,6,0f,0f,1f,1f,g,(int)(e*(1-bt*.4)),.90f,.30f,false);}}private static void cr(){double s=zs.globalScale,r=max(1.5,zr)*s,fk=envelope(zt,.08,.24);int e=(int)round(235*fk*zi);if(e<6)return;int hd=0xFFD97D,cn=0xFFFBE6;Vec3 fo=aa.add(0,.75+.10*sin(ze*.22),0);if(ze<9){double ct=ze/9;ae(tpl,true,fo,r*.85*ec(ct),ID,5,10,0f,0f,1.5f,1.5f,cn,(int)(200*(1-ct)*zi),.30f,.90f,true);}Basis b=be(0f,(ze*.08),.12f);ae(tpl,true,fo,.34*s,b,4,8,(ze*.03),0f,1.2f,1f,cn,e,.90f,.35f,false);ae(tpl,false,fo,.52*s,b,5,8,(-ze*.02),0f,1.4f,1.2f,hd,(int)(e*.72),.55f,.75f,false);ps(ttg,true,aa.add(0,.06,0),UX,UZ,(r*.65)/.84,cn,(int)(e*.65));for(int i=0;i<zs.impactSparks&&!zb.full();i++){double pt=((ze*.04)+i*(1.0/max(1,zs.impactSparks)))%1,ag=i*1.9+pt*1.4,fy=r*.55*(.3+.7*ha(zsd,i));Vec3 du=aa.add(cos(ag)*fy,.12+pt*1.55,sin(ag)*fy);fb(tsp,true,du,zs.sparkSize*s*1.15,ag,(int)(pt*6)%6,cn,(int)(e*sin(pt*PI)));}}private static void ap(FxPresetSpec an,EffectProfile p,Vec3 bi,double t,double af,double jb,double aq,int cd){double s=an.globalScale,r=max(1.5,jb)*s,o=ec(min(1,af/5)),fk=envelope(t,.08,.22);int e=(int)round(245*fk*aq);if(e<6)return;int m=an.bodyColor(p),g=an.coreColor(p);Vec3 es=bi.add(0,.92,0);Basis fg=be(0f,(af*.18),0f);ae(tpl,false,es,.50*s*o,fg,5,9,0f,0f,1f,1f,0x070310,min(254,e+8),.98f,.15f,false);ae(tpl,true,es,.57*s*o,fg,5,9,(af*.10),0f,2f,1.5f,g,e,.18f,1.15f,false);Basis jc=be(.32f,(-af*.11),-.24f);ae(tpl,false,es,1.18*s*o,jc,6,10,(-af*.08),(af*.06),2.2f,1.6f,m,(int)(e*.72),.35f,.92f,true);Basis jv=be(.42f,(af*.20),.18f),jw=be(-.36f,(-af*.16),-.28f);dn(tpl,true,es,jv,.65*s*o,1.48*s*o,.035*s,12,af*.22,false,m,g,(int)(e*.78));dn(tpl,false,es,jw,.75*s*o,1.25*s*o,.025*s,10,-af*.18,false,m,g,(int)(e*.58));for(int i=0;i<an.streamPuffs&&!zb.full();i++){double pt=((af*.085)+ha(cd,i*5))%1,cx=(1-easeInQuad(pt))*r*(.55+.45*ha(cd,i*5+1)),ag=ha(cd,i*5+2)*TAU+pt*4.8,jx=(1-pt)*sh(cd,i*5+3)*.95;Vec3 du=es.add(cos(ag)*cx,jx,sin(ag)*cx),fz=es.subtract(du);if(fz.lengthSqr()>1.0e-4){sb(tsp,true,du,fz.normalize(),an.sparkSize*s*2.8,an.sparkSize*s*.58,i%6,(i&1)==0?g:m,(int)(e*sin(pt*PI)));}}}private static void au(){if(cp==1){double s=zs.globalScale,r=max(2,zr)*s;int e=(int)round(245*(1-zt)*zi);ae(tfc,true,aa.add(0,.9,0),r*ec(zt),ID,5,10,0f,0f,2f,2f,0x8CF4FF,e,.40f,.95f,true);for(int i=0;i<8&&!zb.full();i++){Vec3 bm=sampleSphere(zsd,i*3);dp(aa.add(0,.8,0).add(bm.scale(zt*r*.7)),bm,.85*s,.16*s,ze*.2+i,true,0x1D4E89,0x38C6FF,0xE6FCFF,e);}return;}ap(zs,VOID,aa,zt,ze,zr*.88f,zi,zsd);double s=zs.globalScale,cv=max(1.4,zr*.58)*s;int e=(int)round(240*envelope(zt,.08,.22)*zi);Vec3 es=aa.add(0,.92,0);for(int i=0;i<6&&!zb.full();i++){double ag=(ze*.11)+i*(TAU/6),bob=.22*sin(ze*.25+i);Vec3 jy=es.add(cos(ag)*cv,bob-.28,sin(ag)*cv),he=v(-sin(ag)*.35,1,cos(ag)*.35).normalize();dp(jy,he,.64*s,.14*s,ag*2,true,0x193B68,0x38B6FF,0xE8FAFF,e);}}private static void bs(){double s=zs.globalScale,r=max(1.5,zr)*s;int m=zs.bodyColor(zp),g=zs.coreColor(zp),e=(int)round(240*envelope(zt,.06,.22)*zi);if(e<6)return;Vec3 ic=aa.add(0,.68,0);Basis fg=be(.25f,(ze*.22),-.18f);ae(tpl,true,ic,.38*s,fg,4,8,(ze*.12),0f,1.5f,1.2f,g,e,.88f,.40f,false);double ee=(ze%14)/14,jd=r*(.18+.82*ec(ee));int fp=(int)round(e*(1-ee*.82)*.82);ae(tpl,true,ic,jd,fg,5,10,(-ze*.09),(ze*.07),2.5f,2f,m,fp,.24f,.98f,true);int ci=(int)(ze*.9);double w=zs.ribbonHalfWidth*s;for(int b=0;b<6&&!zb.full();b++){double ag=(TAU*b/6)+sh(zsd+ci,b)*.5;Vec3 end=aa.add(cos(ag)*r*.90,.10+ha(zsd+ci,b+12)*1.35,sin(ag)*r*.90),fm=ic;for(int fn=1;fn<=4&&!zb.full();fn++){double f=fn/4.0;Vec3 pt=ic.lerp(end,f);if(fn<4){pt=pt.add(sh(zsd+ci*19,b*10+fn)*.32,sh(zsd+ci*19,b*10+fn+4)*.32,sh(zsd+ci*19,b*10+fn+8)*.32);}ix(fm,pt,w*1.4,w*1.1,fn*.5f,(fn+1)*.5f,2,m,e,m,(int)(e*.80));rb(fm,pt,w*.78,w*.58,fn*.5f,(fn+1)*.5f,2,g,e,g,e);fm=pt;}}}private static void aw(){double s=zs.globalScale;int aj=zs.shadeColor(zp),m=zs.bodyColor(zp),g=zs.coreColor(zp);if(cp==1){int e=(int)round(245*(1-zt*.65)*zi);if(e<6)return;Vec3 et=aa.lerp(zce,min(1,zt*1.25));double r=max(.28,zr*.42)*s;Basis b=be((ze*.35),(ze*.28),.2f);int hg=zp==VOID?0x12061F:g;ae(tpl,zp!=VOID,et,r*.68,b,4,7,0f,0f,1.2f,1f,hg,e,.92f,.30f,false);ae(tpl,true,et,r,b,4,8,(-ze*.14),(ze*.10),1.6f,1.4f,m,e,.55f,.80f,false);rb(aa,et,r*.35,r*.68,0f,1.2f,1,m,(int)(e*.45),g,e);return;}double r=max(1.4,zr)*s;int e=(int)round(242*pow(1-zt,.72)*zi);if(e<6)return;Vec3 cj=aa.add(0,.55,0);double bv=r*(.22+.78*ec(zt));Basis b=be(.28f,(ze*.16),-.22f);ae(tpl,false,cj,bv*.86,b,5,10,(zt*.8),0f,2f,1.5f,aj,(int)(e*.68),.38f,.85f,true);ae(tpl,true,cj,bv,b,5,10,(-zt*.9),(zt*.5),2.2f,1.6f,cp==3?g:m,(int)(e*.85),.30f,.95f,true);ps(tsw,true,aa.add(0,.08,0),UX,UZ,(bv*1.05)/.84,g,e);for(int i=0;i<zs.impactSparks&&!zb.full();i++){Vec3 bm=sampleSphere(zsd,i*2),du=cj.add(bm.scale(bv*(.55+.55*ha(zsd,i+40))));sb(tsp,true,du,bm,zs.sparkSize*s*2.4,zs.sparkSize*s*.58,min(5,(int)(zt*6)),g,e);}}private static void bx(){double s=zs.globalScale,r=max(2.6,zr)*s;int aj=zs.shadeColor(zp),m=zs.bodyColor(zp),g=zs.coreColor(zp);if(cp==1){int e=(int)round(245*(1-zt)*zi);double jz=r*(.75+.45*ec(zt));gi(tfc,true,aa,jz,.95,0,4,10,0f,0f,3f,2f,m,g,(int)(e*.75),false,0);for(int i=0;i<18&&!zb.full();i++){Vec3 bm=sampleSphere(zsd,i*2);bm=v(bm.x,abs(bm.y)*.9+.1,bm.z).normalize();Vec3 du=aa.add(0,1.4,0).add(bm.scale(r*(.5+.7*ec(zt))));dp(du,bm,.55*s,.14*s,ze*.3+i,true,aj,m,g,e);}return;}double o=ec(min(1,ze/6)),bv=r*(.35+.65*o),fk=envelope(zt,.06,.20);int e=(int)round(215*fk*zi);if(e<5)return;gi(tfc,false,aa,bv,.96,(zsd&7)*.25,5,12,0f,0f,3.5f,2f,m,g,(int)(e*.76),true,zs.ribbonHalfWidth*s*.95);gi(tfc,true,aa,bv*1.005,.96,(zsd&7)*.25,4,12,.2f,.1f,3.5f,2f,g,g,(int)(e*.42),false,0);dn(tfc,false,aa.add(0,.05,0),ID,bv*.80,bv*1.04,.05*s,12,0,false,m,g,(int)(e*.82));int je=currentStyle()==STYLE_CLEAN_TACTICAL?min(12,max(8,zs.shardCount)):max(18,zs.shardCount);for(int i=0;i<je&&!zb.full();i++){double kb=ha(zsd,i*4),kc=ha(zsd,i*4+1),ag=ha(zsd,i*4+2)*TAU+ze*(.09+.05*(i%3)),kd=1-(((ze*.035)+kb)%1),y=.18+kd*(bv*.86),hi=sqrt(max(.05,bv*bv-y*y))*.88,fy=(.22+.78*sqrt(kc))*hi;Vec3 ip=aa.add(cos(ag)*fy,y,sin(ag)*fy),dv=v(-sin(ag),-.32,cos(ag)).normalize();if(i%3==0){fb(tsh,true,ip,.095*s,ag+ze*.15,i%4,g,(int)(e*.85));}else{sb(tsp,true,ip,dv,zs.sparkSize*s*1.6,zs.sparkSize*s*.65,i%6,0xF0FBFF,(int)(e*.80));}}}private static void by(){double s=zs.globalScale,r=max(1.8,zr)*s,o=ec(min(1,ze/6)),fk=envelope(zt,.08,.22);int e=(int)round(220*fk*zi);if(e<6)return;int aj=0x162955,m=zs.bodyColor(zp),g=zs.coreColor(zp);gi(tpl,false,aa,r*o,.86,ze*.025,4,10,(ze*.03),0f,2.5f,1.5f,aj,g,(int)(e*.68),false,0);gi(tfc,true,aa,r*o*1.01,.86,-ze*.018,4,10,0f,0f,2.5f,1.5f,m,g,(int)(e*.44),false,0);dp(aa,v(.06,1,-.04),1.72*s*o,.34*s*o,(zsd&7)*.4,false,aj,m,g,min(252,e+25));for(int k=0;k<3;k++){double ka=k*(TAU/3)+(zsd&3);Vec3 kt=v(cos(ka)*.45,1,sin(ka)*.45).normalize();dp(aa.add(cos(ka)*.22*s,0,sin(ka)*.22*s),kt,.92*s*o,.18*s*o,ka,false,aj,m,g,min(248,e+20));}for(int i=0;i<zs.shardCount&&!zb.full();i++){double ag=(ze*.11)+(TAU*i/max(1,zs.shardCount)),fy=r*o*(.35+.55*ha(zsd,i*2)),y=.20+((ze*.04+i*.19)%1)*(r*.65);fb(tsh,true,aa.add(cos(ag)*fy,y,sin(ag)*fy),.095*s,ag,i%4,g,(int)(e*.85));}}private static void bn(){double s=zs.globalScale,r=max(1.6,zr)*s;int e=(int)round(240*envelope(zt,.08,.22)*zi);if(e<6)return;dp(aa,v(.12,1,-.08),1.45*s,.26*s,.3,false,cp==1?0x6E1E0A:0x163266,cp==1?0xFF6B1A:0x38B6FF,cp==1?0xFFF0B8:0xFFAE52,e);if(cp==0){Basis b=be(.15f,(ze*.18),.1f);ae(tfc,true,aa.add(0,.85,0),r*.78,b,5,10,(ze*.09),0f,2.2f,1.6f,0x4CD9FF,(int)(e*.72),.35f,.90f,true);}else{cq(tpl,false,aa,UP,3.55*s,r*.34,r*.95,.18,6,10,ze*.28,2.4,(-ze*.12),0xFF5E14,0xFFE89E,(int)(e*.85));cq(tpl,true,aa,UP,3.65*s,r*.24,r*.78,.15,5,8,-ze*.34,-2,(-ze*.15),0xFFB340,0xFFFFE0,(int)(e*.65));}}private static void bh(){double s=zs.globalScale;int m=zs.bodyColor(zp),g=zs.coreColor(zp);if(cp==1){int e=(int)round(245*(1-zt*.55)*zi);if(e<6)return;Vec3 ku=aa.lerp(zce,min(1,zt*1.15));ae(tpl,false,ku,.24*s,db,4,7,(ze*.15),0f,1.5f,1f,m,e,.88f,.35f,false);dn(tpl,true,ku,db,.18*s,.36*s,.02*s,8,ze*.45,false,m,g,e);rb(aa,ku,.035*s,.065*s,0f,1.4f,3,m,(int)(e*.55),g,e);return;}double r=max(1.2,zr)*s;int e=(int)round(240*envelope(zt,.06,.24)*zi);if(e<6)return;Basis b=be(.3f,(ze*.2),-.2f);ae(tpl,true,aa.add(0,.85,0),r*.48*(1-zt*.35),b,4,8,(ze*.1),0f,2f,1.5f,m,(int)(e*.78),.45f,.85f,true);eq(tpl,true,aa.add(0,.06,0),UX,UZ,UP,r*.78,.02,8,(ze*.05),m,g,(int)(e*.55),true);double w=zs.ribbonHalfWidth*s*1.15,ke=ec(min(1,ze/5))*2.45*s;for(int i=0;i<8&&!zb.full();i++){double ag=(TAU*i/8)+(zsd&7)*.2;Vec3 kf=aa.add(cos(ag)*r*.82,.05,sin(ag)*r*.82),eu=aa.add(cos(ag+.35)*r*.30,ke*.55,sin(ag+.35)*r*.30),kg=aa.add(cos(ag+.65)*r*.52,ke,sin(ag+.65)*r*.52);double u=(-ze*.22);ix(kf,eu,w*1.25,w,u,u+1f,3,m,e,m,e);rb(kf,eu,w*.68,w*.55,u,u+1f,3,g,e,g,e);rb(eu,kg,w*.68,w*.35,u+1f,u+2f,3,m,e,g,(int)(e*.80));}}private static void bz(){double s=zs.globalScale,r=max(2.2,zr)*s,o=ec(min(1,ze/6)),fk=envelope(zt,.10,.22);int e=(int)round(210*fk*zi);if(e<5)return;boolean ab=(cp==1);int m=ab?zs.bodyColor(zp):0xFFCF6E,g=ab?zs.coreColor(zp):0xFFFDF0;double cc=ze*(ab?.14:.025);eq(tpl,true,aa.add(0,.05,0),UX,UZ,UP,r*o,.02,12,cc,m,g,(int)(e*.52),true);Vec3 el=v(cos(cc),0,sin(cc)),em=v(-sin(cc),0,cos(cc));ps(ttg,true,aa.add(0,.065,0),el,em,(r*o)/.84,g,(int)(e*.85));cq(tpl,true,aa.add(0,.05,0),UP,(ab?1.45:1.15)*s,r*o*.96,r*o*(ab?.82:1.02),0,3,12,cc,ab?1.65:.15,(-ze*(ab?.10:.04)),m,g,(int)(e*.40));for(int i=0;i<zs.impactSparks&&!zb.full();i++){double pt=((ze*(ab?.065:.035))+i*(1.0/max(1,zs.impactSparks)))%1,ag=(TAU*i/max(1,zs.impactSparks))+cc+(ab?pt*2.2:0),fy=r*o*(ab?(.95-pt*.35):.94);Vec3 du=aa.add(cos(ag)*fy,.08+pt*1.35,sin(ag)*fy);fb(tsp,true,du,zs.sparkSize*s,ag,(int)(pt*6)%6,g,(int)(e*(1-pt)));}}private static void ay(){Vec3 kv=zce.subtract(aa);double s=zs.globalScale,hj=2.50*s,o=ec(min(1,ze/4.5)),h=max(1.2,zr)*s*o,fk=envelope(zt,.06,.20);int e=(int)round(220*fk*zi);if(e<6)return;int m=zs.bodyColor(zp),g=zs.coreColor(zp);kr(aa,kv,hj,h,.46*s,(ze*.14),m,g,e,zs.ribbonHalfWidth*s);}private static void av(){Vec3 al=zce.subtract(aa),en=al.lengthSqr()>1.0e-5?al.normalize():UZ,right=v(-en.z,0,en.x);right=right.lengthSqr()>1.0e-5?right.normalize():UX;Vec3 up=UP;double s=zs.globalScale,ek=max(3.2,zr*1.8)*s,cx=.75+ec(zt)*ek;int e=(int)round(242*(1-zt*.78)*zi);if(e<6)return;int m=zs.bodyColor(zp),ga=0xFFE694;for(int i=-2;i<=2&&!zb.full();i++){double ag=i*.26;Vec3 bm=en.scale(cos(ag)).add(right.scale(sin(ag))).normalize(),jf=v(-bm.z,0,bm.x).normalize(),cy=aa.add(0,.85,0).add(bm.scale(cx));eq(ths,false,cy,jf,up,bm,.68*s,.20*s,8,(ze*.08),m,ga,e,true);rb(aa.add(0,.85,0).add(bm.scale(max(.3,cx-1.4))),cy,.04*s,.14*s,0f,1f,1,m,(int)(e*.35),ga,(int)(e*.85));}}private static void cw(){double s=zs.globalScale,r=max(1.8,zr)*s;int m=zs.bodyColor(zp),g=zs.coreColor(zp),iq=0xFFD27D,e=(int)round(238*envelope(zt,.06,.22)*zi);if(e<6)return;if(cp==1){Vec3 eo=aa.add(0,.88,0);Basis hk=be(.10f,(-ze*.22),.06f);dn(ths,false,eo,hk,1.05*s,1.55*s,.14*s,16,-ze*.24,true,iq,g,e);dn(tpl,true,eo,ID,.92*s,1.08*s,.03*s,12,ze*.30,false,m,g,(int)(e*.85));ae(tpl,true,eo,r*.78,hk,5,10,(ze*.09),0f,2.5f,1.8f,m,(int)(e*.38),.18f,.88f,true);return;}Vec3 kh=aa.add(0,.82+.08*sin(ze*.4),0);Basis is=be((ze*.26),(ze*.19),0f),it=be(.95f,(-ze*.24),(ze*.21)),ki=be(-.85f,(ze*.15),(-ze*.28));ae(tpl,true,kh,.48*s,is,4,8,(ze*.12),0f,1.5f,1.2f,g,e,.90f,.35f,false);dn(ths,false,kh,is,.62*s,.78*s,.055*s,10,ze*.2,false,iq,g,e);dn(ths,false,kh,it,.66*s,.82*s,.055*s,10,-ze*.25,false,m,g,e);dn(tpl,true,kh,ki,.70*s,.85*s,.045*s,10,ze*.3,false,g,g,(int)(e*.85));ae(tpl,true,kh,r*.82,it,5,10,(-ze*.08),(ze*.06),2.2f,1.6f,m,(int)(e*.52),.25f,.92f,true);}private static void ao(){double s=zs.globalScale;int jg=0x1FB8E8,id=0x0D5C91,ar=0xEBFCFF,e=(int)round(238*envelope(zt,.06,.20)*zi);if(e<6)return;if(cp==1){configureStyle(STYLE_CRISP_VOXEL,zs.innerDepthLayers);double cv=max(1.85,zr*.75)*s;Vec3 eo=aa.add(0,.82,0);for(int b=0;b<3&&!zb.full();b++){double ck=-(ze*.22)+b*(TAU/3);Vec3 cl=eo.add(cos(ck)*cv,.08*sin(ze*.3+b*2),sin(ck)*cv);Basis hl=be(.14f*sin(ck),(-ze*.65),.14f*cos(ck));dn(tpl,false,cl,hl,.24*s,.66*s,.045*s,10,-ze*.75,false,jg,ar,e);dn(tpl,true,cl,hl,.54*s,.72*s,.030*s,10,-ze*.75,true,ar,ar,e);double fh=ck+.42;Vec3 hm=eo.add(cos(fh)*cv,0,sin(fh)*cv);rb(hm,cl,.05*s,.16*s,0f,1.2f,1,jg,(int)(e*.30),ar,(int)(e*.88));}return;}double r=max(2,zr)*s,o=ec(min(1,ze/6));ae(tpl,false,aa.add(0,1.45*s,0),r*.52*o,be(.2f,(ze*.25),-.15f),5,10,(-ze*.14),(ze*.08),2f,1.5f,id,(int)(e*.85),.70f,.55f,true);cq(tpl,false,aa,UP,3.55*s*o,r*.36*o,r*.98*o,.22,6,12,ze*.30,2.6,(-ze*.14),jg,ar,(int)(e*.82));cq(tpl,true,aa,UP,3.62*s*o,r*.28*o,r*.86*o,.18,5,10,-ze*.22,2.2,(-ze*.18),ar,ar,(int)(e*.52));}private static void at(){double s=zs.globalScale;int e=(int)round(242*envelope(zt,.06,.22)*zi);if(e<6)return;int bu=((int)(ze*.25))%q.length,fi=(bu+2)%q.length,hn=q[bu],ev=q[fi];if(cp==1){Vec3 al=zce.subtract(aa),en=al.lengthSqr()>1.0e-5?v(al.x,0,al.z).normalize():UZ,right=v(-en.z,0,en.x);double o=ec(min(1,ze/4.5));for(int i=0;i<5&&!zb.full();i++){double fan=(i-2)*.42;Vec3 bm=en.scale(cos(fan)).add(right.scale(sin(fan))).normalize();double cx=(.8+i*.65)*s;Vec3 kw=aa.add(bm.scale(cx)),gk=bm.scale(.58).add(0,1,0).normalize();int kj=q[(i+bu)%q.length];dp(kw,gk,(1.85+(i%2)*.55)*s*o,.30*s*o,i*.8,false,0x591B4B,kj,0xFFF2FA,e);}return;}double r=max(2,zr)*s;Vec3 gb=aa.add(0,.55+.12*sin(ze*.22),0);dp(gb,v(.10*sin(ze*.1),1,.10*cos(ze*.1)),1.22*s,.38*s,ze*.12,true,0x4A1942,hn,0xFFFFFF,e);Basis kk=be(.2f,(ze*.08),-.15f);ae(tpl,true,gb.add(0,.55*s,0),r*.76,kk,5,10,(ze*.05),0f,2f,1.5f,ev,(int)(e*.36),.18f,.88f,true);for(int b=0;b<4&&!zb.full();b++){double ag=ze*.15+b*(TAU/4);Vec3 jh=gb.add(cos(ag)*r*.72,.55*s+sin(ag*2)*.45,sin(ag)*r*.72);rb(gb.add(0,.6*s,0),jh,.032*s,.012*s,0f,1f,1,q[(b+bu)%6],e,0xFFFFFF,(int)(e*.35));}}private static void ca(){double s=zs.globalScale,r=max(2,zr)*s;int cm=0x09070F,am=0xB967FF,ho=0xF0D9FF;if(cp==1){int e=(int)round(245*(1-zt)*zi);ae(tpl,false,aa.add(0,.9,0),r*ec(zt),ID,5,10,0f,0f,2f,1.5f,cm,e,.85f,.45f,true);ae(tpl,true,aa.add(0,.9,0),r*1.03*ec(zt),ID,4,10,.2f,0f,2f,1.5f,am,(int)(e*.75),.20f,.95f,true);return;}double o=ec(min(1,ze/6));int e=(int)round(240*envelope(zt,.06,.22)*zi);if(e<6)return;eq(tpl,false,aa.add(0,.05,0),UX,UZ,UP,r*.88*o,.03,12,(ze*.03),cm,am,min(252,e+12),true);cq(tpl,false,aa.add(0,.05,0),UP,1.42*s*o,.52*s*o,.22*s*o,.15,4,8,ze*.08,.8,(-ze*.05),cm,am,min(252,e+10));Vec3 kl=aa.add(0,1.72*s*o+.06*sin(ze*.25),0);ae(tpl,false,kl,.30*s*o,ID,4,8,0f,0f,1f,1f,cm,252,.96f,.20f,false);ae(tpl,true,kl,.35*s*o,ID,4,8,(ze*.06),0f,1.5f,1.2f,am,(int)(e*.82),.18f,1.05f,false);for(int b=0;b<3&&!zb.full();b++){double ag=ze*.07+b*(TAU/3);Vec3 hq=aa.add(cos(ag)*r*.55,.06,sin(ag)*r*.55),ew=hq.add(.12*sin(ze*.2+b),(1.45+.25*b)*s*o,0);rb(hq,ew,.018*s,.018*s,0f,1f,3,am,(int)(e*.75),ho,e);ae(tpl,false,ew,.22*s*o,ID,4,7,0f,0f,1f,1f,cm,e,.95f,.25f,false);ae(tpl,true,ew,.25*s*o,ID,3,7,0f,0f,1f,1f,ho,(int)(e*.68),.15f,1f,false);}}private static void bj(){double s=zs.globalScale;int m=zs.bodyColor(zp),g=zs.coreColor(zp),e=(int)round(240*envelope(zt,.06,.22)*zi);if(e<6)return;if(cp==1){Vec3 al=zce.subtract(aa),cz=al.lengthSqr()>1.0e-4?al.normalize():v(0,0,-1),ei=v(-cz.z,0,cz.x);ei=ei.lengthSqr()>1.0e-4?ei.normalize():UX;Vec3 gc=aa.add(0,.85,0).add(cz.scale(.65));cq(tpl,true,gc,cz,2.2*s,.42*s,.95*s,.10,4,8,ze*.45,2.2,(-ze*.18),m,g,(int)(e*.78));for(int w=-1;w<=1;w+=2){Vec3 gd=gc.add(ei.scale(1.45*w*s)).add(0,.85*s+.18*sin(ze*.4),0).add(cz.scale(.8*s));ix(gc,gd,.16*s,.05*s,0f,1.5f,1,m,e,m,(int)(e*.45));rb(gc,gd,.09*s,.03*s,0f,1.5f,1,g,e,g,(int)(e*.55));}return;}if(cp==2){double r=max(2.5,zr)*s*(.25+.75*ec(zt));for(int i=0;i<8&&!zb.full();i++){double ag=i*(TAU/8)+zt*.6;Vec3 iu=aa.add(cos(ag)*r,.72,sin(ag)*r);ae(tpl,true,iu,.34*s,ID,4,7,(ze*.1),0f,1.4f,1f,(i&1)==0?0xFF7A1A:0x52F296,e,.88f,.40f,false);rb(aa.add(cos(ag)*r*.45,.55,sin(ag)*r*.45),iu,.04*s,.12*s,0f,1f,1,m,(int)(e*.35),g,e);}return;}double r=max(2.2,zr)*s,o=ec(min(1,ze/6));eq(tpl,false,aa.add(0,.06,0),UX,UZ,UP,r*.85*o,.03,12,(ze*.04),0x8F1D0B,g,(int)(e*.78),true);cq(tpl,true,aa,UP,2.55*s*o,.45*s,.85*s,.15,4,8,ze*.25,1.8,(-ze*.14),m,g,(int)(e*.82));if(zr>=2.5f){for(int d=0;d<3&&!zb.full();d++){double da=ze*.06+d*(TAU/3);Vec3 gl=aa.add(cos(da)*r*.68,.05,sin(da)*r*.68);cq(tpl,true,gl,UP,1.75*s*o,.28*s,.52*s,.12,3,7,-ze*.30,1.5,(-ze*.16),0xFF3B1F,g,(int)(e*.75));}}}private static void bk(){double s=zs.globalScale,r=max(1.8,zr)*s;int aj=zs.shadeColor(zp),m=zs.bodyColor(zp),g=zs.coreColor(zp),e=(int)round(238*envelope(zt,.06,.22)*zi);if(e<6)return;if(cp==3){Vec3 iv=aa,ge=zce.subtract(aa),km=ge.lengthSqr()>1.0e-4?ge.normalize():UZ;ae(tpl,true,iv,.52*s*(1-zt*.4),Basis.fromForward(km),4,8,(ze*.15),0f,1.5f,1.2f,g,e,.85f,.45f,false);cq(ths,true,iv,km,r*1.15,.32*s,r*.72*(1-zt*.5),.10,4,10,ze*.35,1.8,(ze*.22),m,g,(int)(e*.75));return;}if(cp==2){double o=ec(min(1,ze/6));Vec3 mid=aa.add(0,1,0);ae(ths,true,mid,r*.92*o,be(.15f,(ze*.05),0f),5,12,(ze*.04),0f,3f,2f,m,(int)(e*.48),.22f,.95f,true);for(int i=0;i<6&&!zb.full();i++){double ag=ze*.06+i*(TAU/6);Vec3 kx=aa.add(cos(ag)*r*.65*o,.85+.15*sin(ze*.2+i),sin(ag)*r*.65*o);dp(kx,UP,.95*s,.22*s,-ag,true,aj,m,g,(int)(e*.88));}return;}if(cp==1){double gf=r*ec(zt);dn(ths,true,aa.add(0,.15,0),ID,gf*.78,gf,.12*s,12,zt,false,m,g,e);for(int i=0;i<6&&!zb.full();i++){double ag=i*(TAU/6)+(zsd&3);Vec3 gm=aa.add(cos(ag)*gf*.85,0,sin(ag)*gf*.85);cq(tpl,true,gm,UP,2.4*s*(1-zt*.3),.28*s,.18*s,0,3,6,ze*.2,.5,(-ze*.12),0xFF4D38,g,(int)(e*.82));}return;}cq(tpl,true,aa,UP,2.65*s,.45*s,r*.85,.12,5,10,ze*.48,2.8,(-ze*.20),0x2CE6D8,0xFF6B4A,(int)(e*.84));for(int b=0;b<4&&!zb.full();b++){double la=ze*.55+b*(TAU/4);Vec3 tip=aa.add(cos(la)*r*.95,.95*s,sin(la)*r*.95);rb(aa.add(0,.95*s,0),tip,.065*s,.025*s,0f,1.5f,1,0xFF4733,e,0xA8FFF9,e);}}private static void cb(){double s=zs.globalScale;int aj=zs.shadeColor(zp),m=zs.bodyColor(zp),g=zs.coreColor(zp),e=(int)round(245*pow(1-zt,.72)*zi);if(e<6)return;Vec3 al=zce.subtract(aa),en=al.lengthSqr()>1.0e-5?al.normalize():UZ;Basis dm=Basis.fromForward(en);if(cp==1){configureStyle(STYLE_DEEP_PARALLAX,zs.innerDepthLayers);double ek=max(3.2,zr*1.45)*s;for(int i=-2;i<=2&&!zb.full();i++){double ag=i*.24;Vec3 bm=en.scale(cos(ag)).add(dm.right().scale(sin(ag))).normalize();double cx=.45+ec(zt)*ek;Vec3 iw=aa.add(bm.scale(cx));double kn=(zt>.65?(.22+(zt-.65)*1.35):.22)*s;ae(tpl,true,iw,kn,dm,3,7,(ze*.15),0f,1.2f,1f,zt>.65?m:g,e,.85f,.45f,false);rb(aa.add(bm.scale(max(.1,cx-1.25))),iw,.025*s,.065*s,0f,1f,1,m,(int)(e*.35),g,e);}return;}if(cp==2){configureStyle(STYLE_DEEP_PARALLAX,zs.innerDepthLayers);double ie=max(4.5,zr*1.75)*s*ec(min(1,zt*1.6));cq(tpl,true,aa,en,ie,.28*s,2.15*s,0,4,10,ze*.35,1.2,(-ze*.25),m,g,(int)(e*.82));return;}if(cp==3){configureStyle(STYLE_CRISP_VOXEL,zs.innerDepthLayers);for(int d=0;d<6&&!zb.full();d++){double da=ze*.28+d*(TAU/6);Vec3 ji=aa.add(cos(da)*1.15*s,.25*sin(da*2),sin(da)*1.15*s);jo(ji,en,.72*s,.095*s,da,0x3D0919,0xFF1F4B,0xFFD6E0,e);}}else if(cp==4){configureStyle(STYLE_DEEP_PARALLAX,zs.innerDepthLayers);double ko=max(2.5,zr)*s*ec(zt);gi(tpl,true,aa.add(0,-.8,0),ko,.85,ze*.1,4,10,0f,0f,2f,1.5f,m,g,(int)(e*.72),false,0);}double ht=max(2.4,zr)*s,gg=.60+ec(zt)*ht,ig=((zsd&3)-1.5)*.24;Vec3 hu=dm.right().scale(cos(ig)).add(dm.up().scale(sin(ig))),hv=dm.up().scale(cos(ig)).subtract(dm.right().scale(sin(ig)));double ef=toRadians(58);int fl=10;Vec3 bq=null,df=null;for(int i=0;i<=fl&&!zb.full();i++){double f=(double)i/fl,ag=-ef+2*ef*f,hw=sin(f*PI);Vec3 hx=en.scale(cos(ag)).add(hu.scale(sin(ag))),dw=aa.add(hx.scale(gg)),ex=aa.add(hx.scale(max(.2,gg-.85*s*hw))).add(hv.scale(.05*hw));if(bq!=null){wqd(tpl,false,df,ex,dw,bq,(f-.1),0f,f,1f,aj,(int)(e*.78),.75f,.45f,false);wqd(tpl,true,df,ex,dw,bq,(f-.1),0f,f,1f,m,(int)(e*.65),.65f,.55f,false);double w=zs.ribbonHalfWidth*s*(.45+.95*hw);rb(bq,dw,w,w,i*.35f,(i+1)*.35f,1,g,e,g,e);}bq=dw;df=ex;}}private static void az(){double s=zs.globalScale;int aj=zs.shadeColor(zp),m=zs.bodyColor(zp),g=zs.coreColor(zp),e=(int)round(245*(1-zt*.68)*zi);if(e<6)return;if(cp==3){Vec3 al=zce.subtract(aa),en=al.lengthSqr()>1.0e-4?v(al.x,0,al.z).normalize():UZ,right=v(-en.z,0,en.x);int eg=(int)round(215*envelope(zt,.08,.22)*zi);double[]offsets={-2.2,-1.15,1.15,2.2};for(int k=0;k<offsets.length&&!zb.full();k++){double lat=offsets[k]*s;Vec3 co=aa.add(right.scale(lat)).subtract(en.scale(.35*abs(offsets[k]))).add(0,.35,0);cq(ths,true,co,UP,1.45*s,.32*s,.22*s,.1,3,6,0,.2,0f,0x38D9FF,0xFFE8A3,(int)(eg*.72));ae(tpl,true,co.add(0,1.65*s,0),.20*s,ID,3,6,0f,0f,1f,1f,0xFFE8A3,eg,.85f,.40f,false);eq(ths,true,co.add(right.scale(-.32*s)).add(0,.95*s,0),right,UP,en,.38*s,.10*s,7,0f,0x38D9FF,0xFFE8A3,eg,true);Vec3 ep=co.add(right.scale(.32*s)).add(0,1.35*s,0);rbc(ep.subtract(en.scale(.5*s)),ep.add(en.scale(1.15*s)),.035*s,.015*s,m,eg,g,eg);}return;}double w=zs.ribbonHalfWidth*s*(1-zt*.45);ix(aa,zce,w*.65,w*1.45,0f,1.5f,1,m,(int)(e*.55),m,e);rb(aa,zce,w*.38,w*.82,0f,1.5f,1,g,(int)(e*.65),g,e);if(cp==1){kq(zce,db,ze*.85+(zsd&7),1.15*s,m,g,e);}else if(cp==2){double cc=ze*.85+(zsd&7);Vec3 el=db.right().scale(cos(cc)).add(db.forward().scale(sin(cc))),em=db.forward().scale(cos(cc)).subtract(db.right().scale(sin(cc)));eq(ths,false,zce,el,em,db.up(),.44*s,.12*s,8,cc,m,g,e,true);}else if(cp==4){jo(zce.subtract(db.forward().scale(.68*s)),db.forward(),.78*s,.095*s,ze*.95+(zsd&7),aj,m,g,e);}else{dp(zce.subtract(db.forward().scale(.60*s)),db.forward(),1.02*s,.11*s,ze*.5,true,aj,m,g,e);}}private static void ba(){double s=zs.globalScale;int aj=zs.shadeColor(zp),m=zs.bodyColor(zp),g=zs.coreColor(zp);if(cp==1){int e=(int)round(225*envelope(zt,.08,.22)*zi);if(e<6)return;double ag=ze*.16;Vec3 fj=aa.add(cos(ag)*1.18*s,.95+.14*sin(ze*.25),sin(ag)*1.18*s),dv=v(-sin(ag),.05,cos(ag)).normalize();dp(fj.subtract(dv.scale(.28*s)),dv,.62*s,.18*s,ag,true,0x1A081F,0xE6194B,0xFFB3C6,e);double gh=ag-.65;Vec3 ih=aa.add(cos(gh)*1.18*s,.90,sin(gh)*1.18*s);ix(ih,fj,.05*s,.16*s,0f,1.2f,3,0x170B24,(int)(e*.35),0xE6194B,e);return;}if(cp==2){double r=max(1.6,zr)*s;int e=(int)round(225*envelope(zt,.08,.24)*zi);if(e<6)return;eq(tpl,false,aa.add(0,.05,0),UX,UZ,UP,r*.78,.03,10,(ze*.04),m,0x70F8FF,(int)(e*.78),true);for(int i=0;i<6&&!zb.full();i++){double bt=((ze*.06)+i*.17)%1,a=i*1.1+ha(zsd,i)*3,d=r*.6*ha(zsd,i+10);Vec3 bub=aa.add(cos(a)*d,.12+bt*.95,sin(a)*d);ae(tpl,true,bub,.13*s*(1-bt*.4),ID,3,6,0f,0f,1f,1f,(i&1)==0?0x8CF4FF:g,(int)(e*(1-bt)),.85f,.35f,false);}return;}if(cp==3){int e=(int)round(240*(1-zt*.75)*zi);if(e<6)return;for(int k=0;k<4&&!zb.full();k++){double f=(k+.5)/4;Vec3 pt=aa.lerp(zce,f);dp(pt,v(.1*(k-1.5),1,.08),.78*s*(1-zt*.4),.16*s,k*.9,false,aj,m,g,e);}return;}Vec3 al=zce.subtract(aa);if(al.lengthSqr()<.04){al=v(0,0,1.4);}Vec3 bm=al.normalize(),ei=v(-bm.z,0,bm.x);ei=ei.lengthSqr()>1.0e-5?ei.normalize():UX;int e=(int)round(225*envelope(zt,.05,.28)*zi);if(e<6)return;double w=zs.ribbonHalfWidth*s*1.25;for(int jj=-1;jj<=1;jj+=2){Vec3 off=ei.scale(.32*jj).add(0,.25,0),a=aa.add(off),b=aa.add(al).add(off);ix(a,b,w*1.35,w*.35,0f,1.6f,zp.ribbonBand(),m,e,m,(int)(e*.25));rb(a,b,w*.75,w*.20,0f,1.6f,zp.ribbonBand(),g,e,g,(int)(e*.30));}for(int i=0;i<zs.impactSparks&&!zb.full();i++){double f=((ze*.12)+ha(zsd,i*3))%1;Vec3 du=aa.lerp(zce,f).add(ei.scale(sh(zsd,i*3+1)*.55)).add(0,.15+ha(zsd,i+9)*.85,0);sb(tsp,true,du,bm,zs.sparkSize*s*2.2,zs.sparkSize*s*.55,i%6,g,e);}}private static void cs(){double fy=max(.4,zr)*zs.impactRingSize*zs.globalScale*(.58+.44*ec(min(1,zt*2)));int m=zs.bodyColor(zp),g=zs.coreColor(zp),e=(int)round(235*(1-zt*.78)*zi);if(e<6)return;double cc=(zsd%11)*.14+zt*.22;Vec3 el=v(cos(cc),0,sin(cc)),em=v(-sin(cc),0,cos(cc));ps(ttg,false,aa.add(0,.08,0),el,em,fy/.84,m,(int)(e*.85));ps(ttg,true,aa.add(0,.08,0),el,em,(fy/.84)*.97,g,(int)(e*.82));}private static void ds(){double scale=max(.6,zr)*zs.globalScale;int m=zs.bodyColor(zp),g=zs.coreColor(zp),e=(int)round(235*(1-zt*.80)*zi);if(e<6)return;cq(tpl,true,aa,UP,2*scale,.55*scale*(1-zt*.5),.18*scale,.15,4,8,ze*.35,1.8,(-zt*2),m,g,(int)(e*.80));}
    private static void renderDawnSanctuary() {
        double s = zs.globalScale;
        double r = max(2.2, zr) * s;
        double o = ec(min(1.0, ze / 5.5));
        double fk = envelope(zt, 0.08, 0.22);
        int e = (int) round(242 * fk * zi);
        if (e < 6) return;
        int aj = zs.shadeColor(zp), m = zs.bodyColor(zp), g = zs.coreColor(zp);
        double spin = ze * 0.065;
        eq(tpl, true, aa.add(0, 0.05, 0), UX, UZ, UP, r * o, 0.03, 14, spin, m, g, (int) (e * 0.68), true);
        Vec3 rx = v(cos(spin), 0, sin(spin)), rz = v(-sin(spin), 0, cos(spin));
        ps(ttg, true, aa.add(0, 0.07, 0), rx, rz, (r * o * 0.92) / 0.84, g, (int) (e * 0.88));
        cq(tpl, true, aa.add(0, 0.05, 0), UP, 1.85 * s * o, r * o * 0.94, r * o * 0.72, 0.08, 4, 12, spin * 1.4, 1.1, -ze * 0.09, m, g, (int) (e * 0.44));
        Vec3 hilt = aa.add(0, 1.95 * s * o + 0.05 * sin(ze * 0.25), 0);
        jo(hilt, v(0, -1, 0), 1.85 * s * o, 0.16 * s, spin * 2.0, aj, m, g, min(255, e + 12));
        dn(ths, true, hilt.subtract(0, 0.35 * s * o, 0), be(0.18f, (float) (ze * 0.18), -0.14f), 0.36 * s, 0.68 * s, 0.04 * s, 10, ze * 0.22, false, m, g, e);
        ae(tpl, true, hilt.subtract(0, 0.35 * s * o, 0), 0.32 * s * o, ID, 4, 8, (float) (ze * 0.1), 0f, 1.5f, 1.2f, g, min(255, e + 15), 0.88f, 0.38f, false);
        int wings = cp == 1 ? 4 : 2;
        for (int w = 0; w < wings && !zb.full(); w++) {
            double baseA = spin * 2.4 + w * (TAU / wings);
            Vec3 prev = aa.add(cos(baseA) * r * 0.35 * o, 0.18, sin(baseA) * r * 0.35 * o);
            for (int st = 1; st <= 6 && !zb.full(); st++) {
                double f = st / 6.0;
                double ha = baseA + f * 1.65;
                double rad = r * o * (0.35 + 0.55 * sin(f * PI * 0.85));
                Vec3 cur = aa.add(cos(ha) * rad, 0.18 + f * 2.15 * s * o, sin(ha) * rad);
                ix(prev, cur, 0.085 * s * (1 - f * 0.4), 0.065 * s * (1 - f * 0.4), f, f + 0.25, 1, m, (int) (e * 0.78), g, (int) (e * (1 - f * 0.35)));
                rb(prev, cur, 0.048 * s * (1 - f * 0.4), 0.036 * s * (1 - f * 0.4), f, f + 0.25, 1, g, e, 0xFFFFFF, (int) (e * (1 - f * 0.35)));
                prev = cur;
            }
        }
    }

    private static void renderVoidAegis() {
        double s = zs.globalScale;
        double r = max(2.4, zr) * s;
        double o = ec(min(1.0, ze / 5.5));
        double bv = r * (0.32 + 0.68 * o);
        double fk = envelope(zt, 0.06, 0.20);
        int e = (int) round(228 * fk * zi);
        if (e < 6) return;
        int aj = zs.shadeColor(zp), m = zs.bodyColor(zp), g = zs.coreColor(zp);
        gi(ths, false, aa, bv, 0.96, ze * 0.025, 5, 14, (float) (ze * 0.02), 0f, 3.5f, 2.0f, aj, m, (int) (e * 0.78), true, zs.ribbonHalfWidth * s * 0.92);
        gi(tpl, true, aa, bv * 1.01, 0.96, -ze * 0.032, 5, 14, (float) (-ze * 0.03), 0.1f, 3.0f, 2.0f, m, g, (int) (e * 0.52), false, 0);
        eq(tpl, true, aa.add(0, 0.05, 0), UX, UZ, UP, bv * 0.98, 0.035, 14, -ze * 0.04, m, g, (int) (e * 0.74), true);
        Basis r1 = be(0.16f, (float) (ze * 0.12), -0.12f);
        Basis r2 = be(-0.18f, (float) (-ze * 0.15), 0.16f);
        dn(ths, true, aa.add(0, bv * 0.42, 0), r1, bv * 0.84, bv * 0.96, 0.045 * s, 14, ze * 0.16, true, m, g, (int) (e * 0.76));
        dn(tpl, true, aa.add(0, bv * 0.68, 0), r2, bv * 0.56, bv * 0.68, 0.035 * s, 12, -ze * 0.20, false, m, g, (int) (e * 0.68));
        Vec3 apex = aa.add(0, bv * 0.94, 0);
        ae(tpl, false, apex, 0.34 * s * o, ID, 4, 8, 0f, 0f, 1f, 1f, 0x090414, min(252, e + 10), 0.95f, 0.22f, false);
        ae(tpl, true, apex, 0.42 * s * o, r1, 4, 8, (float) (ze * 0.08), 0f, 1.6f, 1.2f, g, e, 0.25f, 1.05f, false);
    }

    private static void renderOrbitingSoul() {
        double s = zs.globalScale;
        double r = max(1.2, zr * 0.65) * s;
        double fk = envelope(zt, 0.06, 0.22);
        int e = (int) round(242 * fk * zi);
        if (e < 6) return;
        int aj = zs.shadeColor(zp), m = zs.bodyColor(zp), g = zs.coreColor(zp);
        Vec3 core = aa.add(0, 0.92 + 0.10 * sin(ze * 0.26), 0);
        Basis b1 = be((float) (ze * 0.18), (float) (ze * 0.24), 0.22f);
        Basis b2 = be(-0.75f, (float) (-ze * 0.22), (float) (ze * 0.16));
        Basis b3 = be(0.72f, (float) (ze * 0.15), (float) (-ze * 0.26));
        ae(tpl, false, core, 0.26 * s, b1, 4, 8, 0f, 0f, 1.2f, 1.0f, zp == VOID ? 0x090415 : aj, min(254, e + 8), 0.94f, 0.25f, false);
        ae(tpl, true, core, 0.36 * s, b1, 5, 9, (float) (ze * 0.12), 0f, 1.8f, 1.4f, g, min(255, e + 12), 0.78f, 0.55f, false);
        dn(ths, true, core, b2, 0.46 * s, 0.58 * s, 0.032 * s, 10, ze * 0.28, false, m, g, (int) (e * 0.88));
        dn(tpl, true, core, b3, 0.52 * s, 0.64 * s, 0.026 * s, 10, -ze * 0.32, true, g, 0xFFFFFF, (int) (e * 0.78));
        for (int i = 0; i < 4 && !zb.full(); i++) {
            double ag = ze * 0.20 + i * (TAU / 4.0);
            double orbR = max(0.72 * s, r * 0.58);
            Vec3 sat = core.add(cos(ag) * orbR, 0.18 * sin(ag * 2.0 + i), sin(ag) * orbR);
            Vec3 tail = core.add(cos(ag - 0.55) * orbR, 0.18 * sin((ag - 0.55) * 2.0 + i), sin(ag - 0.55) * orbR);
            dp(sat, v(-sin(ag), 0.35, cos(ag)).normalize(), 0.36 * s, 0.09 * s, ag * 2.0, true, aj, m, g, e);
            rb(tail, sat, 0.025 * s, 0.065 * s, 0f, 1.0f, 1, m, (int) (e * 0.35), g, (int) (e * 0.92));
        }
    }

    private static void renderStrandDervish() {
        double s = zs.globalScale;
        double r = max(1.8, zr) * s;
        double o = ec(min(1.0, ze / 5.0));
        double fk = envelope(zt, 0.06, 0.22);
        int e = (int) round(240 * fk * zi);
        if (e < 6) return;
        int aj = zs.shadeColor(zp), m = zs.bodyColor(zp), g = zs.coreColor(zp);
        cq(tpl, false, aa, UP, 2.75 * s * o, r * 0.30 * o, r * 0.96 * o, 0.16, 5, 10, ze * 0.42, 2.6, -ze * 0.18, aj, m, (int) (e * 0.78));
        cq(ths, true, aa, UP, 2.85 * s * o, r * 0.22 * o, r * 0.82 * o, 0.12, 5, 10, -ze * 0.48, -2.2, -ze * 0.22, m, g, (int) (e * 0.74));
        for (int b = 0; b < 6 && !zb.full(); b++) {
            double ag = ze * 0.44 + b * (TAU / 6.0);
            double h = (0.35 + 0.60 * ((b * 0.37 + ze * 0.045) % 1.0)) * 2.35 * s * o;
            double rad = r * o * (0.42 + 0.48 * (h / max(0.2, 2.35 * s * o)));
            Vec3 pos = aa.add(cos(ag) * rad, h, sin(ag) * rad);
            Vec3 tangent = v(-sin(ag), 0.18, cos(ag)).normalize();
            jo(pos.subtract(tangent.scale(0.32 * s)), tangent, 0.74 * s, 0.095 * s, ag * 2.0, aj, m, g, min(255, e + 10));
            Vec3 wake = aa.add(cos(ag - 0.65) * rad * 0.94, max(0.1, h - 0.14), sin(ag - 0.65) * rad * 0.94);
            ix(wake, pos, 0.035 * s, 0.095 * s, 0f, 1.2f, 3, m, (int) (e * 0.38), g, e);
            rb(wake, pos, 0.020 * s, 0.055 * s, 0f, 1.2f, 3, g, (int) (e * 0.45), 0xFFFFFF, e);
        }
    }

    private static void renderArcMeteor() {
        double s = zs.globalScale;
        double r = max(2.2, zr) * s;
        double fk = pow(1.0 - zt * 0.72, 0.75);
        int e = (int) round(246 * clamp(fk * zi, 0, 1));
        if (e < 6) return;
        int aj = zs.shadeColor(zp), m = zs.bodyColor(zp), g = zs.coreColor(zp);
        double expand = 0.25 + 0.75 * ec(zt);
        Vec3 sky = aa.add(0, 6.2 * s * (1.0 - zt * 0.18), 0);
        Vec3 prev = sky;
        for (int k = 1; k <= 6 && !zb.full(); k++) {
            double f = k / 6.0;
            Vec3 pt = sky.lerp(aa.add(0, 0.15, 0), f);
            if (k < 6) {
                pt = pt.add(sh(zsd + (int) (ze * 2), k * 3) * 0.48 * s, 0, sh(zsd + (int) (ze * 2), k * 3 + 1) * 0.48 * s);
            }
            ix(prev, pt, 0.22 * s, 0.28 * s, f * 2f, (f + 0.2f) * 2f, 2, m, e, m, e);
            rb(prev, pt, 0.11 * s, 0.15 * s, f * 2f, (f + 0.2f) * 2f, 2, g, min(255, e + 15), 0xFFFFFF, min(255, e + 15));
            prev = pt;
        }
        cq(tpl, true, aa, UP, 3.2 * s * (1.0 - zt * 0.25), r * 0.24 * expand, r * 0.68 * expand, 0.14, 4, 10, ze * 0.38, 1.8, -ze * 0.22, m, g, (int) (e * 0.66));
        eq(ths, true, aa.add(0, 0.06, 0), UX, UZ, UP, r * expand, 0.04, 12, ze * 0.12, aj, g, (int) (e * 0.82), true);
        ps(tsw, true, aa.add(0, 0.08, 0), UX, UZ, (r * expand * 1.06) / 0.84, g, e);
        int seedStep = (int) (ze * 0.85);
        for (int a = 0; a < 8 && !zb.full(); a++) {
            double ang = a * (TAU / 8.0) + sh(zsd + seedStep, a) * 0.35;
            Vec3 lp = aa.add(0, 0.22, 0);
            for (int seg = 1; seg <= 4 && !zb.full(); seg++) {
                double sf = seg / 4.0;
                double d = r * expand * sf;
                Vec3 np = aa.add(cos(ang) * d + sh(zsd + seedStep * 13, a * 8 + seg) * 0.28,
                        0.12 + ha(zsd + seedStep * 13, a * 8 + seg + 4) * 0.55 * (1 - sf * 0.5),
                        sin(ang) * d + sh(zsd + seedStep * 17, a * 8 + seg) * 0.28);
                ix(lp, np, 0.075 * s, 0.045 * s, seg * 0.4f, (seg + 1) * 0.4f, 2, m, e, m, (int) (e * 0.75));
                rb(lp, np, 0.042 * s, 0.024 * s, seg * 0.4f, (seg + 1) * 0.4f, 2, g, e, 0xFFFFFF, (int) (e * 0.85));
                lp = np;
            }
        }
    }

    private static void renderPrismLaser() {
        double s = zs.globalScale;
        double fk = envelope(zt, 0.05, 0.20);
        int e = (int) round(244 * fk * zi);
        if (e < 6) return;
        int aj = zs.shadeColor(zp), m = zs.bodyColor(zp), g = zs.coreColor(zp);
        if (cp == 1) {
            Vec3 delta = zce.subtract(aa);
            double len = max(1.5, delta.length());
            Vec3 dir = delta.lengthSqr() > 1.0e-4 ? delta.normalize() : UZ;
            Basis b = Basis.fromForward(dir);
            dn(ths, true, aa, b, 0.28 * s, 0.62 * s, 0.04 * s, 12, ze * 0.45, false, m, g, e);
            dn(tpl, true, aa.add(dir.scale(0.35 * s)), b, 0.18 * s, 0.42 * s, 0.03 * s, 10, -ze * 0.55, true, g, 0xFFFFFF, e);
            int segs = clamp((int) ceil(len / 1.4), 3, 12);
            Vec3 prev = aa;
            for (int i = 1; i <= segs && !zb.full(); i++) {
                double f = (double) i / segs;
                Vec3 cur = aa.lerp(zce, f);
                ix(prev, cur, 0.24 * s, 0.28 * s, -ze * 0.35 + f * 3f, -ze * 0.35 + (f + 0.3f) * 3f, 1, m, e, m, e);
                rb(prev, cur, 0.12 * s, 0.15 * s, -ze * 0.45 + f * 3f, -ze * 0.45 + (f + 0.3f) * 3f, 1, g, min(255, e + 15), 0xFFFFFF, min(255, e + 15));
                prev = cur;
            }
            ae(tpl, true, zce, 0.58 * s * (0.85 + 0.15 * sin(ze * 0.6)), b, 4, 8, (float) (ze * 0.18), 0f, 1.6f, 1.2f, g, e, 0.78f, 0.55f, false);
            return;
        }
        double r = max(2.8, zr) * s;
        Vec3 hub = aa.add(0, 1.15 * s + 0.08 * sin(ze * 0.28), 0);
        Basis hb = be((float) (ze * 0.22), (float) (ze * 0.30), -0.18f);
        dp(hub.subtract(0, 0.42 * s, 0), UP, 0.86 * s, 0.26 * s, ze * 0.25, true, aj, m, g, min(255, e + 10));
        ae(tpl, true, hub, 0.44 * s, hb, 5, 9, (float) (ze * 0.14), 0f, 1.8f, 1.4f, g, min(255, e + 12), 0.82f, 0.48f, false);
        for (int b = 0; b < 6 && !zb.full(); b++) {
            double ang = ze * 0.26 + b * (TAU / 6.0);
            double tilt = -0.18 + 0.12 * sin(ze * 0.18 + b);
            Vec3 end = hub.add(cos(ang) * r, tilt * r, sin(ang) * r);
            int beamCol = zp == RESONANCE ? q[(b + (int) (ze * 0.2)) % q.length] : m;
            ix(hub, end, 0.11 * s, 0.055 * s, -ze * 0.3f, -ze * 0.3f + 2.2f, 1, beamCol, e, beamCol, (int) (e * 0.72));
            rb(hub, end, 0.055 * s, 0.028 * s, -ze * 0.4f, -ze * 0.4f + 2.2f, 1, g, min(255, e + 12), 0xFFFFFF, (int) (e * 0.85));
            fb(ORB, true, end, 0.24 * s, ang, b % 4, beamCol, (int) (e * 0.88));
        }
    }

    private static void renderDaggerRing() {
        double s = zs.globalScale;
        double fk = envelope(zt, 0.06, 0.22);
        int e = (int) round(246 * fk * zi);
        if (e < 6) return;
        int aj = zs.shadeColor(zp), m = zs.bodyColor(zp), g = zs.coreColor(zp);

        if (cp == 1) {
            // Kullervo Recompense inward self-stabbing Vaenn daggers plunging into chest
            Vec3 chest = aa.add(0, 1.05 * s, 0);
            double plunge = ec(min(1.0, zt * 1.45));
            for (int i = 0; i < 6 && !zb.full(); i++) {
                double ag = i * (TAU / 6.0) + (zsd & 7) * 0.22;
                double elev = 0.22 * sin(i * 1.7);
                Vec3 dirIn = v(-cos(ag), -elev, -sin(ag)).normalize();
                double dist = (1.55 - 1.28 * plunge) * s;
                Vec3 hilt = chest.subtract(dirIn.scale(dist + 0.62 * s));
                jo(hilt, dirIn, 0.76 * s, 0.105 * s, ag * 2.0 + ze * 0.35, 0x2B050D, 0xE6193C, 0xFFD6DE, min(255, e + 12));
                Vec3 wake = hilt.subtract(dirIn.scale(0.48 * s));
                ix(wake, hilt, 0.035 * s, 0.085 * s, 0f, 1.0f, 1, 0x590818, (int) (e * 0.45), 0xFF294D, e);
                rb(wake, hilt, 0.018 * s, 0.045 * s, 0f, 1.0f, 1, 0xFF5E7E, (int) (e * 0.55), 0xFFF0F3, e);
            }
            if (plunge > 0.55) {
                double bt = (plunge - 0.55) / 0.45;
                ae(tpl, true, chest, (0.24 + 0.36 * bt) * s, ID, 4, 8, (float) (ze * 0.2), 0f, 1.5f, 1.2f, 0xFF1E42, (int) (e * (1.0 - bt * 0.4)), 0.78f, 0.55f, false);
                for (int k = 0; k < 6 && !zb.full(); k++) {
                    Vec3 spk = sampleSphere(zsd + 31, k * 2);
                    sb(tsp, true, chest.add(spk.scale(0.45 * bt * s)), spk, 0.28 * s, 0.065 * s, k % 6, 0xFFD1DC, e);
                }
            }
            return;
        }

        if (cp == 2) {
            // Storm of Ukko: dark crimson-void storm canopy raining vertical 3D Vaenn daggers
            double r = max(2.8, zr) * s;
            double o = ec(min(1.0, ze / 5.0));
            Vec3 canopy = aa.add(0, 3.45 * s, 0);
            ae(tpl, false, canopy, r * 0.68 * o, be(0.12f, (float) (ze * 0.08), -0.10f), 5, 12, (float) (-ze * 0.05), 0f, 2.4f, 1.6f, 0x16050D, (int) (e * 0.84), 0.85f, 0.40f, true);
            dn(ths, true, canopy.subtract(0, 0.18 * s, 0), be(0.06f, (float) (-ze * 0.14), 0.05f), r * 0.48 * o, r * 0.92 * o, 0.08 * s, 14, ze * 0.18, false, m, g, (int) (e * 0.76));
            eq(tpl, true, aa.add(0, 0.05, 0), UX, UZ, UP, r * 0.92 * o, 0.03, 14, -ze * 0.05, aj, m, (int) (e * 0.54), true);
            for (int i = 0; i < 12 && !zb.full(); i++) {
                double fall = ((ze * 0.115) + ha(zsd, i * 3)) % 1.0;
                double rad = r * 0.86 * sqrt(ha(zsd, i * 3 + 1));
                double ag = ha(zsd, i * 3 + 2) * TAU + ze * 0.03;
                double y = (1.0 - fall) * 3.35 * s + 0.12;
                Vec3 pos = aa.add(cos(ag) * rad, y, sin(ag) * rad);
                jo(pos.add(0, 0.68 * s, 0), v(0, -1, 0), 0.72 * s, 0.095 * s, ag + ze * 0.4, aj, m, g, min(255, e + 10));
                rb(pos.add(0, 1.25 * s, 0), pos.add(0, 0.55 * s, 0), 0.022 * s, 0.052 * s, 0f, 1.0f, 1, m, (int) (e * 0.35), g, (int) (e * 0.90));
                if (fall > 0.84) {
                    double ir = ((fall - 0.84) / 0.16) * 0.62 * s;
                    ps(tsw, true, aa.add(cos(ag) * rad, 0.07, sin(ag) * rad), UX, UZ, ir / 0.84, g, (int) (e * 0.82));
                }
            }
            return;
        }

        if (cp == 3) {
            // Collective Curse: traveling crimson-void curse wave & binding shackle rings
            Vec3 delta = zce.subtract(aa);
            Vec3 fwd = delta.lengthSqr() > 1.0e-4 ? delta.normalize() : UZ;
            Vec3 right = v(-fwd.z, 0, fwd.x);
            right = right.lengthSqr() > 1.0e-4 ? right.normalize() : UX;
            double travel = 0.25 + 0.75 * ec(zt);
            Vec3 front = aa.lerp(zce, travel);
            Basis fb0 = Basis.fromForward(fwd);
            dn(ths, true, front, fb0, 0.45 * s, 1.25 * s, 0.05 * s, 12, ze * 0.32, true, m, g, e);
            for (int k = -2; k <= 2 && !zb.full(); k++) {
                if (k == 0) continue;
                Vec3 wing = front.add(right.scale(k * 0.62 * s)).add(0, 0.18 * sin(ze * 0.4 + k), 0);
                jo(wing.subtract(fwd.scale(0.45 * s)), fwd, 0.74 * s, 0.095 * s, ze * 0.4 + k, aj, m, g, e);
                ix(aa.add(right.scale(k * 0.28 * s)), wing, 0.045 * s, 0.075 * s, 0f, 1.6f, 2, aj, (int) (e * 0.55), m, e);
                rb(aa.add(right.scale(k * 0.28 * s)), wing, 0.022 * s, 0.038 * s, 0f, 1.6f, 2, g, (int) (e * 0.65), 0xFFFFFF, e);
            }
            return;
        }

        // cp == 0: 10 orbiting outward 3D Vaenn daggers / Shrapnel blades
        double r = max(1.45, zr * 0.58) * s;
        Vec3 hub = aa.add(0, 0.96 * s, 0);
        dn(ths, true, hub, be(0.14f, (float) (ze * 0.24), -0.10f), r * 0.74, r * 0.94, 0.035 * s, 14, ze * 0.28, false, m, g, (int) (e * 0.72));
        for (int i = 0; i < 10 && !zb.full(); i++) {
            double ag = ze * 0.34 + i * (TAU / 10.0);
            double bob = 0.12 * sin(ze * 0.30 + i * 1.3);
            Vec3 dirOut = v(cos(ag), 0.08 * sin(i * 2.0), sin(ag)).normalize();
            Vec3 base = hub.add(cos(ag) * r * 0.72, bob, sin(ag) * r * 0.72);
            jo(base, dirOut, 0.74 * s, 0.098 * s, ag * 2.0, aj, m, g, min(255, e + 12));
            Vec3 trail = hub.add(cos(ag - 0.48) * r * 0.78, bob, sin(ag - 0.48) * r * 0.78);
            rb(trail, base.add(dirOut.scale(0.32 * s)), 0.024 * s, 0.058 * s, 0f, 1.0f, 1, m, (int) (e * 0.38), g, (int) (e * 0.92));
        }
    }

    private static void renderNoctuaTome() {
        double s = zs.globalScale;
        double fk = envelope(zt, 0.06, 0.22);
        int e = (int) round(244 * fk * zi);
        if (e < 6) return;
        int aj = zs.shadeColor(zp), m = zs.bodyColor(zp), g = zs.coreColor(zp);

        if (cp == 3) {
            // Pageflight: 3 swooping 3D ethereal Paragrimm Owls with animated flapping wings
            double r = max(2.2, zr * 0.72) * s;
            for (int b = 0; b < 3 && !zb.full(); b++) {
                double ag = ze * 0.22 + b * (TAU / 3.0);
                double h = 1.25 * s + 0.38 * s * sin(ze * 0.18 + b * 2.1);
                Vec3 owl = aa.add(cos(ag) * r, h, sin(ag) * r);
                Vec3 fwd = v(-sin(ag), 0.12 * cos(ze * 0.18 + b * 2.1), cos(ag)).normalize();
                Vec3 right = v(fwd.z, 0, -fwd.x).normalize();
                double flap = sin(ze * 0.72 + b * 1.9) * 0.42 * s;
                dp(owl.subtract(fwd.scale(0.28 * s)), fwd, 0.64 * s, 0.13 * s, ag, true, aj, m, g, min(255, e + 10));
                ae(tpl, true, owl.add(fwd.scale(0.24 * s)), 0.14 * s, ID, 3, 6, 0f, 0f, 1f, 1f, 0xFFF6CC, min(255, e + 16), 0.90f, 0.35f, false);
                for (int side = -1; side <= 1; side += 2) {
                    Vec3 sh0 = owl.add(fwd.scale(0.12 * s));
                    Vec3 sh1 = owl.subtract(fwd.scale(0.20 * s));
                    Vec3 tip0 = sh0.add(right.scale(side * 0.68 * s)).add(0, flap, 0);
                    Vec3 tip1 = sh1.add(right.scale(side * 0.56 * s)).add(0, flap * 0.82, 0).subtract(fwd.scale(0.16 * s));
                    wqd(ths, true, sh1, sh0, tip0, tip1, 0f, 0f, 1f, 1f, m, (int) (e * 0.86), 0.65f, 0.65f, false);
                    rb(sh0, tip0, 0.028 * s, 0.016 * s, 0f, 1f, 1, g, min(255, e + 10), 0xFFFFFF, e);
                }
                Vec3 tailPrev = aa.add(cos(ag - 0.42) * r, h - 0.08 * s, sin(ag - 0.42) * r);
                rb(tailPrev, owl.subtract(fwd.scale(0.25 * s)), 0.022 * s, 0.052 * s, 0f, 1.2f, 1, m, (int) (e * 0.35), g, (int) (e * 0.88));
            }
            return;
        }

        // Shared 3D Open Noctua Tome geometry (front-facing for Light/Dark Verse, shoulder-hovering for Wordwarden)
        Vec3 delta = zce.subtract(aa);
        Vec3 fwd = delta.lengthSqr() > 1.0e-4 ? v(delta.x, 0, delta.z).normalize() : UZ;
        if (fwd.lengthSqr() < 1.0e-4) fwd = UZ;
        Vec3 right = v(-fwd.z, 0, fwd.x).normalize();
        boolean warden = (cp == 2);
        boolean dark = (cp == 1);
        double tomeScale = warden ? 0.72 * s : 1.05 * s;
        Vec3 spine = warden
                ? aa.add(right.scale(0.78 * s)).add(0, 1.48 * s + 0.08 * sin(ze * 0.28), 0).add(fwd.scale(0.35 * s))
                : aa.add(fwd.scale(1.15 * s)).add(0, 1.18 * s + 0.06 * sin(ze * 0.32), 0);

        Vec3 spBot = spine.subtract(0, 0.34 * tomeScale, 0);
        Vec3 spTop = spine.add(0, 0.34 * tomeScale, 0);
        dp(spBot, UP, 0.72 * tomeScale, 0.075 * tomeScale, ze * 0.15, false, 0x3B2308, 0xD4AF37, 0xFFF5CC, min(255, e + 12));
        int pageCol = dark ? 0xFF2B4A : 0xFFE699;
        int trimCol = dark ? 0xFFD1DC : 0xFFFDF0;
        double flutter = 0.08 * sin(ze * 0.45);
        for (int side = -1; side <= 1; side += 2) {
            Vec3 outDir = right.scale(side * cos(0.38 + flutter)).subtract(fwd.scale(sin(0.38 + flutter)));
            Vec3 pOutBot = spBot.add(outDir.scale(0.54 * tomeScale));
            Vec3 pOutTop = spTop.add(outDir.scale(0.54 * tomeScale));
            wqd(ths, false, spBot, spTop, pOutTop, pOutBot, 0f, 0f, 1f, 1f, dark ? 0x2B0712 : 0x4A3514, (int) (e * 0.90), 0.80f, 0.40f, false);
            wqd(tpl, true, spBot.add(fwd.scale(0.015)), spTop.add(fwd.scale(0.015)), pOutTop.add(fwd.scale(0.015)), pOutBot.add(fwd.scale(0.015)),
                    0f, 0f, 1f, 1f, pageCol, (int) (e * 0.85), 0.72f, 0.58f, false);
            rb(pOutBot, pOutTop, 0.022 * tomeScale, 0.022 * tomeScale, 0f, 1f, 1, trimCol, min(255, e + 10), trimCol, min(255, e + 10));
        }
        dn(tpl, true, spine, be(0.22f, (float) (ze * 0.24), 0.12f), 0.48 * tomeScale, 0.64 * tomeScale, 0.025 * tomeScale, 12, ze * 0.30, true, pageCol, trimCol, (int) (e * 0.82));

        if (warden) {
            for (int qn = 0; qn < 2 && !zb.full(); qn++) {
                double qa = ze * 0.32 + qn * PI;
                Vec3 qp = spine.add(cos(qa) * 0.58 * s, 0.16 * sin(qa * 2.0), sin(qa) * 0.58 * s);
                jo(qp, fwd, 0.42 * s, 0.055 * s, qa, 0x4A320A, 0xFFD166, 0xFFFFF0, e);
            }
            rb(spine, spine.add(fwd.scale(1.85 * s)), 0.028 * s, 0.010 * s, 0f, 1.5f, 1, 0xFFD166, (int) (e * 0.78), 0xFFFFFF, (int) (e * 0.30));
            return;
        }

        double r = max(2.2, zr) * s;
        if (dark) {
            // Dark Verse / Tragedy: crossed 3D crimson X-slashes & Tragedy DoT vortex
            Vec3 slashCenter = spine.add(fwd.scale(1.35 * s));
            for (int diag = -1; diag <= 1; diag += 2) {
                Vec3 axis = right.scale(0.78).add(0, diag * 0.62, 0).normalize();
                Vec3 a0 = slashCenter.subtract(axis.scale(r * 0.52));
                Vec3 a1 = slashCenter.add(axis.scale(r * 0.52));
                ix(a0, a1, 0.11 * s, 0.11 * s, 0f, 1.8f, 1, 0x6E081D, e, 0xFF1E42, e);
                rb(a0, a1, 0.055 * s, 0.055 * s, 0f, 1.8f, 1, 0xFF6B8B, min(255, e + 15), 0xFFF0F5, min(255, e + 15));
                jo(a1.subtract(axis.scale(0.45 * s)), axis, 0.68 * s, 0.095 * s, ze * 0.4, 0x2E040D, 0xFF1E42, 0xFFE6EC, e);
            }
            cq(tpl, true, aa, UP, 2.35 * s, r * 0.28, r * 0.76, 0.12, 4, 12, -ze * 0.38, -2.0, -ze * 0.18, 0xD91636, 0xFFD1DC, (int) (e * 0.68));
        } else {
            // Light Verse / Triumph: radiant golden rune seal & calligraphic vitality ribbons
            double o = ec(min(1.0, ze / 4.5));
            ps(ttg, true, aa.add(0, 0.07, 0), right, fwd, (r * 0.88 * o) / 0.84, 0xFFF3B0, (int) (e * 0.88));
            eq(tpl, true, aa.add(0, 0.05, 0), UX, UZ, UP, r * 0.92 * o, 0.03, 14, ze * 0.08, 0xFFB703, 0xFFFBE6, (int) (e * 0.66), true);
            for (int b = 0; b < 3 && !zb.full(); b++) {
                double ag = ze * 0.24 + b * (TAU / 3.0);
                Vec3 p0 = aa.add(cos(ag) * r * 0.68 * o, 0.15, sin(ag) * r * 0.68 * o);
                Vec3 p1 = aa.add(cos(ag + 0.85) * r * 0.42 * o, 1.85 * s * o, sin(ag + 0.85) * r * 0.42 * o);
                rb(p0, p1, 0.055 * s, 0.025 * s, 0f, 1.4f, 1, 0xFFD166, e, 0xFFFFF0, (int) (e * 0.75));
            }
        }
    }

    private static void renderEidolonMacabre() {
        double s = zs.globalScale;
        double fk = envelope(zt, 0.06, 0.22);
        int e = (int) round(242 * fk * zi);
        if (e < 6) return;
        int aj = zs.shadeColor(zp), m = zs.bodyColor(zp), g = zs.coreColor(zp);

        if (cp == 1) {
            // Revenant Thrall Energy Pillar / Caliban Sentient Wrath & Progeny geyser
            double r = max(1.6, zr * 0.65) * s;
            double o = ec(min(1.0, ze / 4.5));
            cq(tpl, true, aa, UP, 2.85 * s * o, 0.34 * s, r * 0.58, 0.14, 5, 10, ze * 0.36, 2.2, -ze * 0.22, 0x2CE6D8, 0xE6FFFC, (int) (e * 0.84));
            cq(ths, true, aa, UP, 2.45 * s * o, 0.22 * s, r * 0.42, 0.10, 4, 8, -ze * 0.42, -1.8, -ze * 0.26, 0xFF4D38, 0xFFF0EB, (int) (e * 0.68));
            ps(ttg, true, aa.add(0, 0.06, 0), UX, UZ, (r * 0.78 * o) / 0.84, 0x70FFF5, (int) (e * 0.82));
            for (int i = 0; i < 3 && !zb.full(); i++) {
                double ag = ze * 0.28 + i * (TAU / 3.0);
                Vec3 shd = aa.add(cos(ag) * r * 0.52, 0.95 * s + 0.25 * sin(ze * 0.3 + i), sin(ag) * r * 0.52);
                dp(shd, UP, 0.68 * s, 0.14 * s, -ag, true, 0x103B3E, 0x2CE6D8, 0xFF6B57, e);
            }
            return;
        }

        if (cp == 2) {
            // Wukong Celestial Twin (zp == SOLAR) or Mirage 4-Clone Hall of Mirrors
            Vec3 delta = zce.subtract(aa);
            Vec3 fwd = delta.lengthSqr() > 1.0e-4 ? v(delta.x, 0, delta.z).normalize() : UZ;
            if (fwd.lengthSqr() < 1.0e-4) fwd = UZ;
            Vec3 right = v(-fwd.z, 0, fwd.x).normalize();
            if (zp == SOLAR) {
                Vec3 base = aa;
                cq(ths, true, base.add(0, 0.12, 0), UP, 1.38 * s, 0.34 * s, 0.24 * s, 0.08, 4, 8, ze * 0.18, 0.4, 0f, 0xFF9F1C, 0xFFF3B0, (int) (e * 0.86));
                ae(tpl, true, base.add(0, 1.66 * s, 0), 0.22 * s, ID, 4, 8, 0f, 0f, 1.2f, 1f, 0xFFF8D6, min(255, e + 12), 0.88f, 0.38f, false);
                dn(tpl, true, base.add(0, 1.88 * s, 0), ID, 0.22 * s, 0.34 * s, 0.022 * s, 10, ze * 0.3, true, 0xFFB703, 0xFFFFFF, e);
                jo(base.add(right.scale(0.36 * s)).add(0, 1.05 * s, 0), fwd.add(0, 0.35, 0).normalize(), 1.25 * s, 0.075 * s, ze * 0.25, 0x5C3806, 0xFFB703, 0xFFFBE6, e);
                return;
            }
            double[][] offsets = {{0, 1.65}, {0, -1.55}, {1.65, 0.15}, {-1.65, 0.15}};
            for (int k = 0; k < 4 && !zb.full(); k++) {
                Vec3 pos = aa.add(right.scale(offsets[k][0] * s)).add(fwd.scale(offsets[k][1] * s));
                int col = q[(k + (int) (ze * 0.15)) % q.length];
                cq(ths, true, pos.add(0, 0.10, 0), UP, 1.35 * s, 0.30 * s, 0.20 * s, 0.08, 3, 8, ze * 0.22 + k, 0.3, 0f, col, 0xFFFFFF, (int) (e * 0.72));
                ae(tpl, true, pos.add(0, 1.62 * s, 0), 0.19 * s, ID, 3, 7, 0f, 0f, 1f, 1f, 0xFFF5FF, (int) (e * 0.86), 0.85f, 0.42f, false);
                dn(tpl, true, pos.add(0, 0.95 * s, 0), be(0.2f, (float) (ze * 0.25 + k), 0f), 0.28 * s, 0.40 * s, 0.02 * s, 8, ze * 0.3, false, col, 0xFFFFFF, (int) (e * 0.74));
                rb(pos.add(0, 1.25 * s, 0), pos.add(0, 1.25 * s, 0).add(fwd.scale(1.15 * s)), 0.022 * s, 0.008 * s, 0f, 1f, 1, col, (int) (e * 0.78), 0xFFFFFF, (int) (e * 0.25));
            }
            return;
        }

        if (cp == 3) {
            // Mirage Sleight of Hand glittering 3D Prism Jewel trap
            Vec3 gem = aa.add(0, 0.62 * s + 0.10 * sin(ze * 0.32), 0);
            int c0 = q[((int) (ze * 0.25)) % q.length];
            int c1 = q[((int) (ze * 0.25) + 2) % q.length];
            dp(gem.subtract(0, 0.32 * s, 0), UP, 0.68 * s, 0.22 * s, ze * 0.30, true, 0x3D144C, c0, 0xFFFFFF, min(255, e + 12));
            dn(ths, true, gem, be(0.35f, (float) (ze * 0.34), -0.25f), 0.32 * s, 0.46 * s, 0.025 * s, 10, ze * 0.38, true, c1, 0xFFFFFF, (int) (e * 0.84));
            ps(ttg, true, aa.add(0, 0.06, 0), UX, UZ, (1.15 * s) / 0.84, c0, (int) (e * 0.78));
            return;
        }

        // cp == 0: Revenant 5-Beam Danse Macabre / Caliban Fusion Strike
        double r = max(3.6, zr) * s;
        Vec3 hub = aa.add(0, 1.04 * s, 0);
        cq(tpl, true, aa, UP, 2.25 * s, 0.38 * s, 0.22 * s, 0.08, 4, 10, ze * 0.45, 1.6, -ze * 0.22, 0x2CE6D8, 0xFFF2EB, (int) (e * 0.78));
        eq(ths, true, aa.add(0, 0.05, 0), UX, UZ, UP, r * 0.92, 0.03, 14, ze * 0.14, 0x2CE6D8, 0xFF5247, (int) (e * 0.56), true);
        for (int b = 0; b < 5 && !zb.full(); b++) {
            double ang = ze * 0.46 + b * (TAU / 5.0);
            double pitch = 0.08 * sin(ze * 0.30 + b * 1.4);
            Vec3 end = hub.add(cos(ang) * r, pitch * r, sin(ang) * r);
            int outer = (b & 1) == 0 ? 0x2CE6D8 : 0xFF4D38;
            ix(hub, end, 0.13 * s, 0.075 * s, -ze * 0.4f, -ze * 0.4f + 2.6f, 1, outer, e, outer, (int) (e * 0.78));
            rb(hub, end, 0.065 * s, 0.038 * s, -ze * 0.5f, -ze * 0.5f + 2.6f, 1, 0xFFF7F2, min(255, e + 15), 0xFFFFFF, (int) (e * 0.92));
            fb(ORB, true, end, 0.26 * s, ang, b % 4, outer, (int) (e * 0.90));
        }
    }

    private static void renderSporeMiasma() {
        double s = zs.globalScale;
        double fk = envelope(zt, 0.06, 0.22);
        int e = (int) round(242 * fk * zi);
        if (e < 6) return;
        int aj = zs.shadeColor(zp), m = zs.bodyColor(zp), g = zs.coreColor(zp);

        if (cp == 1) {
            // Saryn Molt: standing 3D serpentine shedding decoy effigy
            double o = ec(min(1.0, ze / 4.5));
            cq(tpl, false, aa.add(0, 0.06, 0), UP, 1.72 * s * o, 0.42 * s, 0.24 * s, 0.12, 5, 10, ze * 0.16, 1.4, -ze * 0.08, 0x184D2B, 0x52F296, min(252, e + 8));
            ae(tpl, true, aa.add(0, 1.82 * s * o, 0), 0.24 * s * o, be(0.1f, (float) (ze * 0.18), 0f), 4, 8, 0f, 0f, 1.4f, 1.2f, 0xB8FF66, e, 0.86f, 0.42f, false);
            gi(tfc, true, aa, 1.35 * s * o, 1.15, -ze * 0.08, 4, 10, 0f, 0f, 2.2f, 1.6f, 0x3CE87A, 0xD9FF8C, (int) (e * 0.42), false, 0);
            for (int k = 0; k < 3 && !zb.full(); k++) {
                double ag = ze * 0.22 + k * (TAU / 3.0);
                Vec3 p0 = aa.add(cos(ag) * 0.52 * s, 0.22 * s, sin(ag) * 0.52 * s);
                Vec3 p1 = aa.add(cos(ag + 1.2) * 0.36 * s, 1.58 * s * o, sin(ag + 1.2) * 0.36 * s);
                rb(p0, p1, 0.042 * s, 0.022 * s, 0f, 1.4f, 3, 0x3CE87A, e, 0xE2FFB8, e);
            }
            return;
        }

        if (cp == 2) {
            // Saryn Miasma: dual-layer emerald-magenta Viral & Corrosive bio-cyclone
            double r = max(3.6, zr) * s;
            double o = ec(min(1.0, ze / 5.0));
            cq(tpl, false, aa, UP, 3.15 * s * o, r * 0.36 * o, r * 0.98 * o, 0.20, 6, 12, ze * 0.32, 2.4, -ze * 0.16, 0x2BD968, 0xB8FF78, (int) (e * 0.78));
            cq(ths, true, aa, UP, 3.35 * s * o, r * 0.26 * o, r * 0.84 * o, 0.16, 5, 10, -ze * 0.38, -2.0, -ze * 0.20, 0xC84BFF, 0xFFE0FF, (int) (e * 0.70));
            eq(tpl, true, aa.add(0, 0.05, 0), UX, UZ, UP, r * 0.94 * o, 0.035, 14, ze * 0.08, 0x2BD968, 0xD94BFF, (int) (e * 0.62), true);
            for (int i = 0; i < 10 && !zb.full(); i++) {
                double pt = ((ze * 0.06) + ha(zsd, i * 3)) % 1.0;
                double ag = ha(zsd, i * 3 + 1) * TAU + pt * 2.8;
                double rad = r * o * (0.28 + 0.65 * ha(zsd, i * 3 + 2));
                Vec3 pod = aa.add(cos(ag) * rad, 0.25 + pt * 2.65 * s, sin(ag) * rad);
                fb(ORB, true, pod, (0.18 + 0.10 * sin(pt * PI)) * s, ag, i % 4, (i & 1) == 0 ? 0x52F296 : 0xE066FF, (int) (e * sin(pt * PI)));
            }
            return;
        }

        // cp == 0: Pustule Spore pods & venomous tendrils
        Vec3 center = aa.lerp(zce, min(1.0, 0.35 + 0.65 * ec(zt)));
        for (int i = 0; i < 5 && !zb.full(); i++) {
            double ag = ze * 0.24 + i * (TAU / 5.0);
            double pulse = 1.0 + 0.18 * sin(ze * 0.55 + i);
            Vec3 pod = center.add(cos(ag) * 0.58 * s, 0.18 * sin(ag * 2.0), sin(ag) * 0.58 * s);
            ae(tpl, false, pod, 0.22 * s * pulse, be(0.2f, (float) ag, 0.1f), 4, 7, 0f, 0f, 1.2f, 1f, aj, e, 0.88f, 0.35f, false);
            ae(tpl, true, pod, 0.27 * s * pulse, ID, 4, 7, (float) (ze * 0.12), 0f, 1.4f, 1.2f, (i & 1) == 0 ? m : g, (int) (e * 0.84), 0.55f, 0.78f, false);
            rb(center, pod, 0.032 * s, 0.055 * s, 0f, 1.0f, 3, m, (int) (e * 0.65), g, e);
        }
    }

    private static void renderRedlineRush() {
        double s = zs.globalScale;
        double fk = envelope(zt, 0.05, 0.22);
        int e = (int) round(244 * fk * zi);
        if (e < 6) return;
        int aj = zs.shadeColor(zp), m = zs.bodyColor(zp), g = zs.coreColor(zp);

        if (cp == 1) {
            // Gauss Redline & Kinetic Plating: twin shoulder exhaust jets + 3D tachometer halo + kinetic arcs
            Vec3 hub = aa.add(0, 1.15 * s, 0);
            dn(ths, true, hub, be(0.22f, (float) (ze * 0.42), -0.18f), 0.72 * s, 0.96 * s, 0.04 * s, 14, ze * 0.48, true, 0xFF3B30, 0x70F8FF, e);
            dn(tpl, true, hub, be(-0.18f, (float) (-ze * 0.36), 0.22f), 0.58 * s, 0.70 * s, 0.025 * s, 12, -ze * 0.40, false, m, g, (int) (e * 0.84));
            for (int side = -1; side <= 1; side += 2) {
                Vec3 vent = aa.add(side * 0.44 * s, 1.36 * s, -0.18 * s);
                Vec3 jetAx = v(side * 0.48, 0.72, -0.50).normalize();
                cq(tpl, true, vent, jetAx, 1.25 * s, 0.09 * s, 0.28 * s, 0.06, 3, 8, ze * 0.55, 1.4, -ze * 0.30, 0xFF4D29, 0x99FFFF, min(255, e + 12));
            }
            for (int b = 0; b < 5 && !zb.full(); b++) {
                double ag = ze * 0.52 + b * (TAU / 5.0);
                Vec3 spk = hub.add(cos(ag) * 0.95 * s, 0.35 * sin(ze * 0.6 + b), sin(ag) * 0.95 * s);
                sb(tsp, true, spk, v(-sin(ag), 0.25, cos(ag)).normalize(), 0.36 * s, 0.075 * s, b % 6, (b & 1) == 0 ? 0x8CF4FF : 0xFF6B4A, e);
            }
            return;
        }

        if (cp == 2) {
            // Gauss Thermal Sunder: persistent Cryo (STASIS) or Inferno (SOLAR) elemental ring
            double r = max(2.8, zr) * s;
            double o = ec(min(1.0, ze / 4.5));
            boolean heat = (zp == SOLAR);
            int cOuter = heat ? 0xFF5414 : 0x2EA8FF;
            int cCore = heat ? 0xFFF0B3 : 0xE6FAFF;
            eq(tpl, true, aa.add(0, 0.05, 0), UX, UZ, UP, r * o, 0.035, 16, ze * (heat ? 0.14 : -0.10), cOuter, cCore, (int) (e * 0.68), true);
            dn(ths, true, aa.add(0, 0.18 * s, 0), ID, r * 0.84 * o, r * 1.02 * o, 0.10 * s, 16, ze * 0.22, true, cOuter, cCore, (int) (e * 0.86));
            for (int i = 0; i < 8 && !zb.full(); i++) {
                double ag = i * (TAU / 8.0) + (heat ? ze * 0.08 : 0.0);
                Vec3 rim = aa.add(cos(ag) * r * 0.92 * o, 0.05, sin(ag) * r * 0.92 * o);
                if (heat) {
                    cq(tpl, true, rim, UP, 1.65 * s * o, 0.24 * s, 0.44 * s, 0.10, 3, 7, ze * 0.35 + i, 1.5, -ze * 0.18, 0xFF4500, cCore, (int) (e * 0.80));
                } else {
                    Vec3 tilt = v(cos(ag) * 0.22, 1.0, sin(ag) * 0.22).normalize();
                    dp(rim, tilt, 1.28 * s * o, 0.22 * s * o, ag, false, 0x143361, cOuter, cCore, min(255, e + 8));
                }
            }
            return;
        }

        if (cp == 3) {
            // Rhino Stomp: golden tectonic shockwave + 8 stasis-levitating monolith boulders
            double r = max(3.6, zr) * s;
            double expand = 0.30 + 0.70 * ec(min(1.0, zt * 1.8));
            eq(ths, true, aa.add(0, 0.06, 0), UX, UZ, UP, r * expand, 0.04, 16, ze * 0.04, 0xC97A16, 0xFFF0B8, (int) (e * 0.76), true);
            ps(tsw, true, aa.add(0, 0.08, 0), UX, UZ, (r * expand * 1.04) / 0.84, 0xFFE599, e);
            for (int i = 0; i < 8 && !zb.full(); i++) {
                double ag = i * (TAU / 8.0) + ha(zsd, i) * 0.35;
                double rad = r * (0.38 + 0.52 * ha(zsd, i + 10));
                double lift = (0.85 + 0.75 * ha(zsd, i + 20)) * s * ec(min(1.0, ze / 4.0));
                Vec3 rock = aa.add(cos(ag) * rad, lift + 0.06 * sin(ze * 0.12 + i), sin(ag) * rad);
                Vec3 ax = v(sh(zsd, i * 2) * 0.45, 1.0, sh(zsd, i * 2 + 1) * 0.45).normalize();
                dp(rock, ax, 0.62 * s, 0.24 * s, ze * 0.05 + i, true, 0x3D2B14, 0xD99B26, 0xFFF3CC, min(255, e + 10));
                dn(tpl, true, rock, be(0.25f * i, (float) (ze * 0.08), 0.15f), 0.30 * s, 0.42 * s, 0.018 * s, 8, ze * 0.10, false, 0xFFB703, 0xFFFDF0, (int) (e * 0.72));
            }
            return;
        }

        // cp == 0: Nested 3D supersonic Mach cones & kinetic shock rings along dash vector
        Vec3 delta = zce.subtract(aa);
        Vec3 fwd = delta.lengthSqr() > 1.0e-4 ? delta.normalize() : UZ;
        Basis fb0 = Basis.fromForward(fwd);
        Vec3 nose = aa.add(0, 0.92 * s, 0).add(fwd.scale(1.85 * s));
        cq(tpl, true, nose, fwd.scale(-1), 2.45 * s, 0.14 * s, 1.28 * s, 0.08, 4, 12, ze * 0.48, 1.6, -ze * 0.28, m, g, (int) (e * 0.84));
        cq(ths, true, nose.subtract(fwd.scale(0.35 * s)), fwd.scale(-1), 1.95 * s, 0.10 * s, 0.92 * s, 0.06, 4, 10, -ze * 0.52, -1.2, -ze * 0.32, g, 0xFFFFFF, (int) (e * 0.68));
        for (int k = 0; k < 3 && !zb.full(); k++) {
            Vec3 rc = nose.subtract(fwd.scale((0.55 + k * 0.68) * s));
            double rr = (0.48 + k * 0.34) * s;
            dn(tpl, true, rc, fb0, rr * 0.82, rr, 0.03 * s, 12, ze * 0.4 + k, true, m, g, (int) (e * (1.0 - k * 0.18)));
        }
    }

    private static void renderAntimatterWormhole() {
        double s = zs.globalScale;
        double fk = envelope(zt, 0.06, 0.22);
        int e = (int) round(242 * fk * zi);
        if (e < 6) return;
        int aj = zs.shadeColor(zp), m = zs.bodyColor(zp), g = zs.coreColor(zp);

        if (cp == 1) {
            // Nova Antimatter Drop: dense dark-core sphere with glowing plasma shell & accretion rings
            double r = max(0.38, zr * 0.34) * s;
            Vec3 orb = aa.add(0, 0.12 * sin(ze * 0.32), 0);
            Basis b1 = be((float) (ze * 0.24), (float) (ze * 0.32), 0.18f);
            Basis b2 = be(-0.68f, (float) (-ze * 0.28), 0.35f);
            ae(tpl, false, orb, r * 0.72, ID, 5, 9, 0f, 0f, 1f, 1f, 0x05020D, min(255, e + 12), 0.98f, 0.14f, false);
            ae(tpl, true, orb, r * 0.96, b1, 5, 10, (float) (ze * 0.14), 0f, 1.8f, 1.4f, g, min(255, e + 12), 0.42f, 0.96f, false);
            dn(ths, true, orb, b1, r * 1.12, r * 1.48, 0.03 * s, 12, ze * 0.38, true, m, g, (int) (e * 0.88));
            dn(tpl, true, orb, b2, r * 1.18, r * 1.42, 0.024 * s, 10, -ze * 0.42, false, g, 0xFFFFFF, (int) (e * 0.76));
            return;
        }

        if (cp == 2) {
            // Nova Wormhole: entry & exit 3D vertical portal gates linked by a spatial fold tunnel
            Vec3 ent = aa.add(0, 1.05 * s, 0);
            Vec3 ext = zce.add(0, 1.05 * s, 0);
            Vec3 delta = ext.subtract(ent);
            double dist = delta.length();
            Vec3 fwd = dist > 1.0e-4 ? delta.scale(1.0 / dist) : UZ;
            Basis gateBasis = Basis.fromForward(fwd);
            Vec3[] gates = {ent, ext};
            for (Vec3 gp : gates) {
                eq(tpl, false, gp, gateBasis.right(), gateBasis.up(), fwd, 0.92 * s, 0.03 * s, 14, ze * 0.18, 0x070312, m, (int) (e * 0.88), true);
                dn(ths, true, gp, gateBasis, 0.82 * s, 1.14 * s, 0.045 * s, 14, ze * 0.34, true, m, g, min(255, e + 12));
            }
            int segs = clamp((int) ceil(dist / 2.2), 3, 14);
            for (int strand = 0; strand < 2 && !zb.full(); strand++) {
                Vec3 prev = ent;
                for (int i = 1; i <= segs && !zb.full(); i++) {
                    double f = (double) i / segs;
                    double twist = f * TAU * 1.5 - ze * 0.35 + strand * PI;
                    double rad = 0.28 * s * sin(f * PI);
                    Vec3 cur = ent.lerp(ext, f)
                            .add(gateBasis.right().scale(cos(twist) * rad))
                            .add(gateBasis.up().scale(sin(twist) * rad));
                    rb(prev, cur, 0.036 * s, 0.036 * s, f * 2f, (f + 0.2f) * 2f, 3, m, (int) (e * 0.72), g, (int) (e * 0.88));
                    prev = cur;
                }
            }
            return;
        }

        if (cp == 3) {
            if (zp == SOLAR) {
                // Wisp Fused Reservoir: 3-petal Vitality (emerald), Haste (crimson) & Shock (cyan) lotus pod
                double o = ec(min(1.0, ze / 4.5));
                ps(ttg, true, aa.add(0, 0.06, 0), UX, UZ, (2.25 * s * o) / 0.84, 0xFFE599, (int) (e * 0.82));
                eq(tpl, true, aa.add(0, 0.05, 0), UX, UZ, UP, 2.35 * s * o, 0.025, 14, ze * 0.06, 0xFFB703, 0xFFFBE6, (int) (e * 0.58), true);
                dp(aa.add(0, 0.12, 0), UP, 1.35 * s * o, 0.18 * s * o, ze * 0.12, false, 0x4D3208, 0xFFB703, 0xFFFDF0, e);
                int[] petalCols = {0x3CE87A, 0xFF3B5C, 0x38D9FF};
                for (int k = 0; k < 3 && !zb.full(); k++) {
                    double ag = ze * 0.20 + k * (TAU / 3.0);
                    Vec3 petal = aa.add(cos(ag) * 0.72 * s * o, 1.28 * s * o + 0.10 * sin(ze * 0.3 + k * 2), sin(ag) * 0.72 * s * o);
                    Vec3 tilt = v(cos(ag) * 0.42, 1.0, sin(ag) * 0.42).normalize();
                    dp(petal.subtract(tilt.scale(0.28 * s)), tilt, 0.62 * s * o, 0.15 * s * o, ag, true, 0x1A1426, petalCols[k], 0xFFFFFF, min(255, e + 12));
                }
                return;
            }
            // Nova Molecular Prime: expanding translucent antimatter wavefront dome
            double r = max(2.6, zr) * s;
            gi(tpl, true, aa, r, 0.92, ze * 0.06, 5, 14, (float) (ze * 0.04), 0f, 3.2f, 2.0f, m, g, (int) (e * 0.56), true, 0.06 * s);
            dn(ths, true, aa.add(0, 0.22 * s, 0), ID, r * 0.90, r * 1.03, 0.055 * s, 16, ze * 0.18, true, m, g, (int) (e * 0.88));
            ps(tsw, true, aa.add(0, 0.08, 0), UX, UZ, (r * 1.04) / 0.84, g, (int) (e * 0.84));
            return;
        }

        // cp == 0: Nova Null Star inclined Keplerian antimatter orbits
        Vec3 core = aa.add(0, 1.02 * s, 0);
        for (int p = 0; p < 3 && !zb.full(); p++) {
            Basis plane = be(0.55f * (p - 1), (float) (ze * 0.14 + p * 1.05), 0.38f * ((p & 1) == 0 ? 1 : -1));
            dn(tpl, true, core, plane, 0.92 * s, 1.02 * s, 0.018 * s, 12, ze * 0.26 + p, false, m, g, (int) (e * 0.48));
        }
        for (int i = 0; i < 8 && !zb.full(); i++) {
            double inc = 0.52 * ((i % 3) - 1);
            double ag = ze * 0.32 + i * (TAU / 8.0);
            double x = cos(ag) * 1.02 * s;
            double z = sin(ag) * 1.02 * s;
            double y = sin(ag + i) * inc * 0.85 * s;
            Vec3 star = core.add(x, y, z);
            ae(tpl, false, star, 0.095 * s, ID, 3, 6, 0f, 0f, 1f, 1f, 0x070312, min(255, e + 10), 0.96f, 0.18f, false);
            ae(tpl, true, star, 0.145 * s, ID, 3, 6, 0f, 0f, 1f, 1f, g, min(255, e + 14), 0.55f, 0.85f, false);
            double lag = ag - 0.38;
            Vec3 prev = core.add(cos(lag) * 1.02 * s, sin(lag + i) * inc * 0.85 * s, sin(lag) * 1.02 * s);
            rb(prev, star, 0.018 * s, 0.042 * s, 0f, 1f, 1, m, (int) (e * 0.35), g, (int) (e * 0.90));
        }
    }
}
