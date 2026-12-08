import { load } from 'assets://js/lib/cheerio.min.js';

let extValue = '';

async function init(ext) {
  extValue = String(ext || 'default');
  local.set('ext_md5', md5X(extValue));
}

async function home(filter) {
  return JSON.stringify({
    class: [
      { type_id: '1', type_name: '纪录片' },
      { type_id: '2', type_name: '动画' },
    ],
    list: [
      {
        vod_id: 'cat_1',
        vod_name: `CatVod演示(${extValue})`,
        vod_pic: 'https://example.org/cat1.jpg',
        vod_remarks: local.get('ext_md5').slice(0, 8),
      },
    ],
  });
}

async function category(tid, pg, filter, extend) {
  const year = (extend && extend.year) || 'all';
  return JSON.stringify({
    page: Number(pg),
    list: [
      {
        vod_id: `cat_${tid}_${pg}`,
        vod_name: `分类${tid}-第${pg}页-${year}`,
        vod_pic: 'https://example.org/cat.jpg',
        vod_remarks: '1080P',
      },
    ],
  });
}

async function detail(id) {
  return JSON.stringify({
    list: [
      {
        vod_id: id,
        vod_name: `CatVod详情:${id}`,
        vod_play_from: '线路A',
        vod_play_url: `第1集$stream://${id}`,
      },
    ],
  });
}

async function search(wd, quick, pg) {
  return JSON.stringify({
    page: Number(pg || 1),
    list: [{ vod_id: `cat_s_${wd}`, vod_name: `CatVod搜索:${wd}`, vod_pic: '', vod_remarks: quick ? 'quick' : 'full' }],
  });
}

async function play(flag, id) {
  return JSON.stringify({ parse: 0, url: `https://media.example.org/${flag}/${encodeURIComponent(id)}.m3u8` });
}

export default { init, home, category, detail, search, play };
