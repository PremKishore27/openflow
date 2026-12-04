package com.openflow.android

/**
 * Everyday English words (lower case). Vocabulary corrections leave these alone, so a vocabulary entry such as
 * "Mark" or "Notion" doesn't change "mark" or "nation" in ordinary sentences. Not exhaustive: about 1,300 of the
 * most frequent words plus common words that are often also names or product names.
 */
object CommonWords {
    private const val LIST = """
a about above across act action actually add address after again against age ago agree air all allow almost alone
along already also although always am among amount an and animal another answer any anyone anything appear apple
apply area arm army around arrive art article as ask at attack attention away baby back bad bag ball bank bar base
basic be bear beat beautiful because become bed been before begin behind being believe below best better between
big bill bird bit black blood blue board boat body book born both bottom box boy brain break bring brother brown
build building business busy but buy by call came camera can cannot capital car card care carry case cat catch
cause cell center central century certain chair chance change character charge check child children choice choose
church city claim class clause clean clear close club coach coat code cold collection college color come common
community company compare computer concern condition consider contain continue control cook cool copy corner cost
could count country couple course court cover create crime cross cup current customer cut dad dark data date
daughter day dead deal dear death debate decade decide deep defense degree design detail develop die difference
different difficult dinner direction director discover discuss disease do doctor dog door down draw dream dress
drink drive drop drug during each early earth east easy eat economy edge education effect effort eight either
election else employee end energy enjoy enough enter entire environment especially even evening event ever every
everybody everyone everything evidence exactly example executive exist expect experience expert explain eye face
fact factor fail fall family far fast father fear federal feel feeling few field fight figure file fill film final
finally financial find fine finger finish fire firm first fish five floor fly focus follow food foot for force
foreign forget form former forward four free friend from front full fund future game garden gas general get girl
give glass go goal god gold good government great green ground group grow growth guess gun guy hair half hall hand
hang happen happy hard have he head health hear heart heat heavy help her here herself high him himself his history
hit hold holiday home hope hospital hot hotel hour house how however huge human hundred husband i idea identify if
image imagine impact important improve in include including increase indeed indicate individual industry
information inside instead interest interesting international into investment involve is issue it item its itself
job join joke just keep key kid kill kind kitchen know knowledge land language large last late later laugh law
lawyer lay lead leader learn least leave left leg legal less let letter level lie life light like likely line list
listen little live local long look lose loss lot love low lunch machine magazine main maintain major make man manage
management manager many mark market marriage material matter may maybe me mean measure media medical meet meeting
member memory mention message method middle might military milk million mind minute miss mission model modern
moment money month more morning most mother motion mouth move movement movie mr mrs much music must my myself name
nation national natural nature near nearly necessary need network never new news newspaper next nice night nine no
none nor north not note nothing notice notion now number occur of off offer office officer official often oh oil ok
okay old on once one only onto open operation opportunity option or orange order organization other others our out
outside over own owner page pain painting paper parent part particular partner party pass past patient pattern pay
peace people per perform performance perhaps period person personal phone physical pick picture piece place plan
plant play player please point police policy political poor popular population position positive possible power
practice prepare present president pressure pretty prevent price print private probably problem process produce
product production professional program project property protect prove provide public pull purpose push put
quality question quick quickly quite race radio raise range rate rather reach read ready real reality realize
really reason receive recent recently record red reduce reflect region relate relationship religious remain
remember remove report represent republican require research resource respond response rest result return reveal
rich right rise risk river road rock role room rule run safe same save say scene school science score sea season
seat second section security see seek seem sell send senior sense series serious serve service set seven several
shake share she shoot short shot should shoulder show side sign significant similar simple simply since sing
single sister sit site situation six size skill skin small smile so social society soldier some somebody someone
something sometimes son song soon sort sound source south southern space speak special specific speech spend sport
spring staff stage stand standard star start state statement station stay step still stock stop store story
strategy street strong structure student study stuff style subject success successful such suddenly suffer
suggest summer support sure surface system table take talk task tax teach teacher team technology television tell
ten tend term test than thank thanks that the their them themselves then theory there these they thing think third
this those though thought thousand threat three through throughout throw thus ticket time to today together
tomorrow tonight too top total tough toward town trade traditional training travel treat treatment tree trial trip
trouble true truth try turn tv two type under understand unit until up upon us use usually valley value various
very victim view visit voice vote wait walk wall want war watch water way we weapon wear week weight well west
western what whatever when where whether which while white who whole whom whose why wide wife will win wind window
wish with within without woman wonder word work worker world worry would write writer wrong yard yeah year yes yet
you young your yourself
april august bill bob brown cash chase cook dawn faith frank grace hope iris jack joy june lily march may miles
mike nick pat rose ruby sky summer will win victor york sun moon river forest stone hill lake page grant hunter
king rich carter mason parker baker fisher bishop banks brook wood white young black green gray hall bell
amazon apple windows word excel teams slack zoom notion office outlook chrome edge safari android signal
telegram line snap spark discord drive docs sheets photos maps music keep calendar mail messages phone contacts
camera gallery files settings store play pay wallet health fitness weather clock alarm timer notes reminders
""" + """
able accept access account achieve actor adult advice affect afford afraid afternoon agency agent ahead aid aim
alarm album alive amazing ancient angry announce annual anybody anyway apart apartment approach approve argue
arrange artist assume attempt attend audience author available average avoid award aware balance band basis
battle beach beauty bedroom beer beginning benefit beyond bike birth birthday blame blank block blow boss bother
bowl brand bread breakfast bridge brief bright broad budget bus button cake calm campaign cancel cancer candidate
capable captain career careful category celebrate challenge champion channel chapter chart cheap chicken chief
chocolate cinema circle citizen classic client climate coffee colleague comfortable comment commit communication
complete complex concept confirm conflict congress connect connection contact content context contract
contribute conversation corporate correct council counter county courage cousin crash crazy credit crew crisis
critical crowd culture curious customer cycle daily damage dance danger dangerous deadline debt decision declare
deliver demand deny department depend describe desk despite destroy device diet dinner direct dirty disagree
discount dish display distance divide document dollar double doubt download downtown dozen draft drama driver
dry due duty eager earn ease edit editor effective efficient egg elect element email emergency emotion empty
encourage engine engineer enormous entrance episode equal error escape essay estate estimate evaluate exact exam
excellent exchange excited exciting exercise exhibit expand expensive explore export express extend extra
extreme fair false famous fan fancy fashion fat favor favorite feature fee female fiction finance fit fix flat
flight flow flower folk follow football forever formal fortune frame frequent fresh fruit fuel fun funny
furniture gain gallery gap gather gift glad global grab grade grand grandmother grass gray guard guest guide
guitar habit handle hate headline hello hero hey hi hide highway hire hole honest honey horse host household
hungry hurry hurt ice ideal ignore ill illness income independent index initial injury inner input insist
install instance insurance intend interview introduce invest invite iron island jacket joint journal journey
judge juice jump junior jury justice kick kid king kiss knee knife knock label lack lady lake laptop laughter
launch layer lazy league lean lecture lesson library license lift limit link liquid literally load loan
location lock logo lonely loose lord lose lucky mad mail male mall map marketing master match math meal meat
mechanic medicine menu mess metal mile mirror mistake mix mobile mode moon mostly motor mountain mouse muscle
museum mystery narrow nasty native neck negative neighbor nervous net neutral newly noise normal nose novel
nurse object obvious ocean odd okay online opinion ordinary origin output pack package pair palace panel pants
parking path pause peak pen pencil percent perfect permit pet photo phrase pilot pink pipe pitch planet plate
platform plenty pocket poem poet pool post pot potato pound powerful praise pray premium press prime prince
princess principle prior prize profile profit promise proper proposal proud pure purple puzzle queen quiet quit
quote rain random rare raw react reader recipe recommend recover refuse regular reject release relief rely
remind remote rent repair repeat replace reply request rescue reserve resident resolve respect restaurant
retire review reward ride ring roll roof root rough round route routine row royal rub ruin rush sad salad salary
sale salt sample sand satisfy sauce scale scared schedule screen script search secret select senate sentence
separate session settle severe sex shadow shape sharp sheet shelf shell shift shine ship shirt shock shoe shop
shower shut sick silence silly silver sir sleep slide slightly slow smart smell smoke snow soft software soil
solid solution solve sorry soul soup spare speaker speed spell spirit split spot spread square stable stair
steal steel stick stomach stone storm strange stranger stress stretch strike string stroke struggle studio
stupid submit suit sugar sum sunny super supply surprise survey suspect sweet swim switch symbol talent tall tank
tape target taste tea tear tech teen temperature temporary tennis tent terrible text theme therefore thick thin
throat tie tight till tip tired title toe tone tool tooth topic touch tour tower toy track traffic train
transfer transport trash trend trick truck trust twice uncle union unique universe university unless unusual
update upper upset urban urge useful user vacation van variety vehicle version video village virus vision
visitor volume wage wake warm warn wash waste wave weak wealth wedding weekend welcome wet wheel whisper wild
wine winner winter wire wise witness wood wooden worth wrap yellow yesterday zone
"""

    private val WORDS: Set<String> = LIST.split(Regex("\\s+")).filter { it.isNotEmpty() }.toSet()

    private val SUFFIXES = listOf("'s", "’s", "ing", "ers", "es", "ed", "er", "ly", "s", "d")

    /** True for a listed word, or a plural/inflection of one ("notions", "marked", "nations"). */
    fun contains(word: String): Boolean {
        val w = word.lowercase()
        if (w in WORDS) return true
        for (s in SUFFIXES) {
            if (w.length > s.length + 2 && w.endsWith(s)) {
                val stem = w.dropLast(s.length)
                if (stem in WORDS || (stem + "e") in WORDS) return true
            }
        }
        return false
    }
}
