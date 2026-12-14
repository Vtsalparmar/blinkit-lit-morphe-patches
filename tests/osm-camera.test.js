const assert=require('node:assert/strict');
const fs=require('node:fs'),vm=require('node:vm');
let instance;
class MockMap {
    constructor(options){
        this.options=options; this.center=options.center; this.zoom=options.zoom;
        this.callbacks={};this.moving=false;
        const handler=()=>({enable(){},disable(){},disableRotation(){}});
        this.dragPan=handler();this.touchZoomRotate=handler();this.doubleClickZoom=handler();
        instance=this;
    }
    on(name,fn){this.callbacks[name]=fn;}
    resize(){}
    jumpTo(c){if(c.center)this.center=c.center;if(c.zoom!==undefined)this.zoom=c.zoom;this.callbacks.moveend?.();}
    getCenter(){return this.center;}
    getZoom(){return this.zoom;}
    unproject(){return {lng:this.center[0],lat:this.center[1]};}
    isMoving(){return this.moving;}
    isStyleLoaded(){return true;}
    areTilesLoaded(){return true;}
}
const win={innerWidth:400,innerHeight:800};
vm.runInNewContext(fs.readFileSync('patches/src/main/resources/blinkit/osm/map.js','utf8'),{window:win,document:{getElementById:()=>({style:{}})},maplibregl:{Map:MockMap}});
const api=win.vtsMap, layout={x:.5,y:.4,locked:false};
assert.equal(api.selection(layout),null);
api.camera({center:[72.8,22.7],zoom:17,bearing:0,x:.5,y:.4,interactive:true,serial:1});
assert.equal(instance.options.interactive,true);
assert.equal(api.selection(layout).ready,false);
instance.callbacks.idle();
let first=api.selection(layout);
assert.equal(first.ready,true);assert.equal(first.serial,1);
assert.equal(first.lat,22.7);assert.ok(Math.abs(first.lon-72.8)<1e-8);
instance.moving=true;instance.center=[72.9,22.8];
assert.equal(api.selection(layout).moving,true);
instance.moving=false;instance.callbacks.moveend();
let moved=api.selection(layout);
assert.equal(moved.lat,22.8);assert.ok(Math.abs(moved.lon-72.9)<1e-8);
assert.ok(moved.revision>first.revision);
api.camera({center:[73,23],zoom:16,bearing:0,x:.5,y:.4,interactive:true,serial:2});
let searched=api.selection(layout);
assert.equal(searched.serial,2);assert.equal(searched.lat,23);assert.equal(searched.lon,73);
console.log('Independent camera bridge contract passed (mock renderer)');
