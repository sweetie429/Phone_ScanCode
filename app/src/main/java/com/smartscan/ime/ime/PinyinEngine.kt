package com.smartscan.ime.ime

object PinyinEngine {
    private val phraseCandidates = mapOf(
        "nihao" to listOf("你好"),
        "zaijian" to listOf("再见"),
        "xiexie" to listOf("谢谢"),
        "zhongwen" to listOf("中文"),
        "zhongguo" to listOf("中国"),
        "ceshi" to listOf("测试"),
        "shuru" to listOf("输入"),
        "shurufa" to listOf("输入法"),
        "shurukuang" to listOf("输入框"),
        "gongneng" to listOf("功能"),
        "saoma" to listOf("扫码"),
        "tiaoma" to listOf("条码"),
        "erweima" to listOf("二维码"),
        "paizhao" to listOf("拍照"),
        "xiangji" to listOf("相机"),
        "shebei" to listOf("设备"),
        "shouji" to listOf("手机"),
        "xiaomi" to listOf("小米"),
        "xitong" to listOf("系统"),
        "rongqi" to listOf("容器"),
        "rongqima" to listOf("容器码"),
        "rongqibianhao" to listOf("容器编号"),
        "wuliao" to listOf("物料"),
        "wuliaoma" to listOf("物料码"),
        "wuliaobianhao" to listOf("物料编号"),
        "cangku" to listOf("仓库"),
        "cangkudaima" to listOf("仓库代码"),
        "kuwei" to listOf("库位"),
        "huowei" to listOf("货位"),
        "tuopan" to listOf("托盘"),
        "tuopanhao" to listOf("托盘号"),
        "xianghao" to listOf("箱号"),
        "xiangma" to listOf("箱码"),
        "chuku" to listOf("出库"),
        "ruku" to listOf("入库"),
        "shangjia" to listOf("上架"),
        "xiajia" to listOf("下架"),
        "pandian" to listOf("盘点"),
        "dingdan" to listOf("订单"),
        "dingdanhao" to listOf("订单号"),
        "gongdan" to listOf("工单"),
        "gongdanhao" to listOf("工单号"),
        "pici" to listOf("批次"),
        "caigou" to listOf("采购"),
        "shengchan" to listOf("生产"),
        "lingliao" to listOf("领料"),
        "faliao" to listOf("发料"),
        "baogong" to listOf("报工"),
        "zhijian" to listOf("质检"),
        "renwu" to listOf("任务"),
        "shuliang" to listOf("数量"),
        "queren" to listOf("确认"),
        "quxiao" to listOf("取消"),
        "qingchu" to listOf("清除"),
        "quanbu" to listOf("全部"),
        "keyi" to listOf("可以"),
        "buneng" to listOf("不能"),
        "haode" to listOf("好的"),
        "meiyou" to listOf("没有"),
        "qingwen" to listOf("请问"),
        "chenggong" to listOf("成功"),
        "shibai" to listOf("失败"),
        "gongsi" to listOf("公司"),
        "gonghao" to listOf("工号"),
        "mingcheng" to listOf("名称"),
        "bianhao" to listOf("编号"),
        "weixin" to listOf("微信"),
        "qiyeweixin" to listOf("企业微信"),
        "liaotian" to listOf("聊天"),
        "liaotiankuang" to listOf("聊天框"),
        "shijian" to listOf("时间"),
        "riqi" to listOf("日期"),
        "jintian" to listOf("今天"),
        "mingtian" to listOf("明天"),
        "went" to listOf("问题"),
        "wenti" to listOf("问题")
    )

    private val syllableCandidates = mapOf(
        "a" to listOf("啊", "阿"),
        "ai" to listOf("爱", "埃"),
        "an" to listOf("安", "按"),
        "ang" to listOf("昂"),
        "ba" to listOf("把", "八", "吧"),
        "bai" to listOf("白", "百"),
        "ban" to listOf("班", "办", "半"),
        "bao" to listOf("包", "报", "宝"),
        "bei" to listOf("备", "北", "被"),
        "ben" to listOf("本"),
        "bi" to listOf("比", "笔", "必"),
        "bian" to listOf("编", "变", "边"),
        "biao" to listOf("标", "表"),
        "bie" to listOf("别"),
        "bin" to listOf("宾"),
        "bo" to listOf("波", "播"),
        "bu" to listOf("不", "部"),
        "cai" to listOf("才", "材", "采"),
        "cang" to listOf("仓", "藏"),
        "ce" to listOf("测", "册"),
        "cha" to listOf("查", "差"),
        "chan" to listOf("产", "缠"),
        "chang" to listOf("长", "常", "厂"),
        "che" to listOf("车", "撤"),
        "cheng" to listOf("成", "程", "城"),
        "chi" to listOf("吃", "迟"),
        "chu" to listOf("出", "处"),
        "chuan" to listOf("传", "船"),
        "chuang" to listOf("窗"),
        "ci" to listOf("次", "此"),
        "cong" to listOf("从"),
        "cuo" to listOf("错"),
        "da" to listOf("大", "打"),
        "dai" to listOf("代", "带", "待"),
        "dan" to listOf("单", "但"),
        "dao" to listOf("到", "道"),
        "de" to listOf("的", "得"),
        "deng" to listOf("等", "登"),
        "di" to listOf("地", "第"),
        "dian" to listOf("点", "电"),
        "ding" to listOf("定", "订"),
        "dong" to listOf("动", "东"),
        "du" to listOf("度", "读"),
        "dui" to listOf("对", "队"),
        "duo" to listOf("多"),
        "e" to listOf("额", "饿"),
        "en" to listOf("嗯"),
        "er" to listOf("二", "而"),
        "fa" to listOf("法", "发"),
        "fan" to listOf("返", "反", "饭"),
        "fang" to listOf("放", "方"),
        "fei" to listOf("非", "飞"),
        "fen" to listOf("分", "份"),
        "feng" to listOf("封", "风"),
        "fu" to listOf("复", "服", "付"),
        "gao" to listOf("高", "告"),
        "ge" to listOf("个", "各"),
        "gen" to listOf("跟", "根"),
        "gong" to listOf("工", "公"),
        "gou" to listOf("够", "购"),
        "guan" to listOf("管", "关"),
        "guang" to listOf("光"),
        "gui" to listOf("归", "规"),
        "hao" to listOf("好", "号"),
        "he" to listOf("和", "核"),
        "hei" to listOf("黑"),
        "hen" to listOf("很"),
        "hou" to listOf("后"),
        "hua" to listOf("化", "话"),
        "huan" to listOf("换", "还"),
        "hui" to listOf("会", "回"),
        "huo" to listOf("货", "获"),
        "ji" to listOf("机", "及", "记"),
        "jia" to listOf("加", "家", "架"),
        "jian" to listOf("件", "检", "见"),
        "jiang" to listOf("将", "讲"),
        "jiao" to listOf("叫", "交"),
        "jie" to listOf("接", "结", "解"),
        "jin" to listOf("进", "今"),
        "jing" to listOf("经", "精"),
        "jiu" to listOf("就", "九"),
        "ju" to listOf("具", "据"),
        "ka" to listOf("卡"),
        "kai" to listOf("开"),
        "kan" to listOf("看"),
        "ku" to listOf("库"),
        "kuai" to listOf("快", "块"),
        "kuang" to listOf("框", "况"),
        "lai" to listOf("来"),
        "lan" to listOf("栏", "蓝"),
        "li" to listOf("里", "理", "离"),
        "lian" to listOf("联", "连"),
        "liao" to listOf("料", "了"),
        "lie" to listOf("列"),
        "ling" to listOf("零", "领"),
        "liu" to listOf("流", "六"),
        "ma" to listOf("码", "吗", "马"),
        "mi" to listOf("米", "密"),
        "mei" to listOf("没", "每"),
        "men" to listOf("们", "门"),
        "ming" to listOf("名", "明"),
        "mu" to listOf("目"),
        "na" to listOf("拿", "那"),
        "nei" to listOf("内"),
        "neng" to listOf("能"),
        "ni" to listOf("你", "尼"),
        "nian" to listOf("年"),
        "nin" to listOf("您"),
        "pan" to listOf("盘", "判"),
        "pei" to listOf("配"),
        "pi" to listOf("批"),
        "pin" to listOf("品"),
        "qi" to listOf("器", "起", "期"),
        "qian" to listOf("前", "签"),
        "qing" to listOf("请", "清"),
        "qu" to listOf("去", "区"),
        "quan" to listOf("全", "权"),
        "que" to listOf("确", "缺"),
        "ren" to listOf("人", "认"),
        "ri" to listOf("日"),
        "rong" to listOf("容"),
        "ru" to listOf("入"),
        "sao" to listOf("扫"),
        "se" to listOf("色"),
        "sha" to listOf("啥"),
        "shan" to listOf("删", "山"),
        "shang" to listOf("上"),
        "she" to listOf("设"),
        "shen" to listOf("审", "身"),
        "sheng" to listOf("生", "升"),
        "shi" to listOf("是", "时", "事", "试"),
        "shu" to listOf("输", "数", "书"),
        "shua" to listOf("刷"),
        "shuang" to listOf("双"),
        "shui" to listOf("水"),
        "shun" to listOf("顺"),
        "si" to listOf("四", "司"),
        "song" to listOf("送"),
        "sou" to listOf("搜"),
        "su" to listOf("速"),
        "suan" to listOf("算"),
        "sui" to listOf("随"),
        "ta" to listOf("他", "它"),
        "tai" to listOf("台"),
        "tang" to listOf("堂"),
        "ti" to listOf("提", "体"),
        "tiao" to listOf("条", "调"),
        "tong" to listOf("同", "通"),
        "tou" to listOf("投"),
        "tu" to listOf("图"),
        "tuo" to listOf("托"),
        "wai" to listOf("外"),
        "wan" to listOf("完", "晚"),
        "wei" to listOf("位", "微", "为"),
        "wen" to listOf("文", "问"),
        "wo" to listOf("我"),
        "wu" to listOf("物", "五", "无"),
        "xi" to listOf("西", "系"),
        "xia" to listOf("下"),
        "xiao" to listOf("小", "消", "销"),
        "xian" to listOf("先", "线", "现"),
        "xiang" to listOf("箱", "相", "向"),
        "xie" to listOf("谢", "写"),
        "xin" to listOf("新", "信"),
        "xing" to listOf("行", "型"),
        "xu" to listOf("需", "序"),
        "yao" to listOf("要"),
        "ye" to listOf("也", "页"),
        "yi" to listOf("一", "已", "以"),
        "yin" to listOf("音", "印"),
        "ying" to listOf("应", "英"),
        "yong" to listOf("用"),
        "you" to listOf("有", "又"),
        "yu" to listOf("语", "余"),
        "yuan" to listOf("原", "员"),
        "yun" to listOf("运"),
        "zai" to listOf("在", "再"),
        "zan" to listOf("暂"),
        "ze" to listOf("则"),
        "zhe" to listOf("这", "者"),
        "zhen" to listOf("真"),
        "zheng" to listOf("正", "整"),
        "zhi" to listOf("只", "制", "知"),
        "zhong" to listOf("中", "种"),
        "zhou" to listOf("周"),
        "zhu" to listOf("主", "注"),
        "zhuang" to listOf("装"),
        "zi" to listOf("字", "自"),
        "zou" to listOf("走"),
        "zuo" to listOf("做", "左")
    )

    private val syllables = syllableCandidates.keys.sortedByDescending { it.length }
    private val phraseInitials by lazy {
        phraseCandidates.keys.associateWith { pinyin -> initialsFor(pinyin) }
    }

    fun candidates(input: String): List<String> {
        val pinyin = input.lowercase().filter { it in 'a'..'z' }
        if (pinyin.isBlank()) return emptyList()

        return buildList {
            addAll(phraseCandidates[pinyin].orEmpty())
            addAll(syllableCandidates[pinyin].orEmpty())
            addAll(segmentedCandidates(pinyin))
            addAll(initialCandidates(pinyin))
            addAll(prefixCandidates(pinyin))
            add(pinyin)
        }.distinct().take(MAX_CANDIDATES)
    }

    private fun segmentedCandidates(pinyin: String): List<String> {
        return segmentPaths(pinyin)
            .filter { it.size > 1 }
            .sortedWith(
                compareBy<List<String>> { it.size }
                    .thenByDescending { path -> path.sumOf { it.length } }
            )
            .flatMap { path -> pathToCandidates(path) }
            .distinct()
    }

    private fun initialCandidates(pinyin: String): List<String> {
        if (pinyin.length < MIN_INITIAL_QUERY_LENGTH) return emptyList()
        return phraseCandidates
            .filter { (key, _) -> phraseInitials[key]?.startsWith(pinyin) == true }
            .toList()
            .sortedWith(
                compareBy<Pair<String, List<String>>> { it.first.length }
                    .thenBy { it.first }
            )
            .flatMap { it.second }
    }

    private fun prefixCandidates(pinyin: String): List<String> {
        return phraseCandidates
            .filterKeys { key -> key.length > pinyin.length && key.startsWith(pinyin) }
            .toList()
            .sortedWith(
                compareBy<Pair<String, List<String>>> { it.first.length }
                    .thenBy { it.first }
            )
            .flatMap { it.second }
    }

    private fun pathToCandidates(path: List<String>): List<String> {
        val firstChoice = path.joinToString(separator = "") { syllableCandidates.getValue(it).first() }
        if (path.size > MAX_ALTERNATE_SEGMENT_LENGTH) return listOf(firstChoice)

        val secondChoice = path.joinToString(separator = "") { syllable ->
            syllableCandidates.getValue(syllable).getOrElse(1) { syllableCandidates.getValue(syllable).first() }
        }
        return listOf(firstChoice, secondChoice).distinct()
    }

    private fun segmentPaths(pinyin: String): List<List<String>> {
        val results = mutableListOf<List<String>>()
        fun dfs(index: Int, path: MutableList<String>) {
            if (results.size >= MAX_SEGMENT_PATHS) return
            if (index == pinyin.length) {
                results += path.toList()
                return
            }

            syllables
                .filter { syllable -> pinyin.startsWith(syllable, index) }
                .forEach { syllable ->
                    path += syllable
                    dfs(index + syllable.length, path)
                    path.removeAt(path.lastIndex)
                }
        }
        dfs(index = 0, path = mutableListOf())
        return results
    }

    private fun initialsFor(pinyin: String): String {
        val path = segmentPaths(pinyin).minByOrNull { it.size } ?: return pinyin.take(1)
        return path.joinToString(separator = "") { it.first().toString() }
    }

    private const val MIN_INITIAL_QUERY_LENGTH = 2
    private const val MAX_ALTERNATE_SEGMENT_LENGTH = 4
    private const val MAX_SEGMENT_PATHS = 10
    private const val MAX_CANDIDATES = 12
}
