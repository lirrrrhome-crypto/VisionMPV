var rule = {
  title: '示例动态 DRPY 源',
  host: '',
  class_name: '电影&剧集',
  class_url: 'movie&tv',
  url: '/list/fyclass/fypage',
  searchUrl: '/search?wd=**&pg=fypage',
  预处理: 'js: local.set("boot_token", CryptoJS.MD5("vision-drpy").toString());',
  推荐: `js:
    const sign = local.get("boot_token");
    VODS = [{
      vod_id: "drpy_101",
      vod_name: "星际穿越(" + sign.slice(0, 6) + ")",
      vod_pic: "https://example.org/p101.jpg",
      vod_remarks: "4K HDR"
    }];
  `,
  一级: `js:
    const sampleHtml = '<div class="grid"><a class="item" href="/vod/201" title="流浪地球"><em>HD</em><img src="/img/201.jpg"/></a></div>';
    const cards = pdfa(sampleHtml, '.grid&&.item');
    VODS = cards.map(frag => ({
      vod_id: pdfh(frag, 'a&&href'),
      vod_name: pdfh(frag, 'a&&title') + ' [' + MY_CATE + '#p' + MY_PAGE + ']',
      vod_pic: pd(frag, 'img&&src', 'https://example.org'),
      vod_remarks: pdfh(frag, 'em&&Text')
    }));
  `,
  二级: `js:
    VOD = {
      vod_id: input,
      vod_name: '详情:' + input,
      vod_play_from: '主线路',
      vod_play_url: '正片$play_token_' + input
    };
  `,
  搜索: `js:
    VODS = [{
      vod_id: 'srch_' + KEY,
      vod_name: '搜索命中:' + KEY,
      vod_pic: 'https://example.org/s.jpg',
      vod_remarks: 'p' + MY_PAGE
    }];
  `,
  lazy: `js:
    input = { parse: 0, url: 'https://cdn.example.org/stream/' + encodeURIComponent(input) + '.m3u8', header: { Referer: 'https://example.org/' } };
  `,
};
