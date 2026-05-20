package com.proyecto.petpulseia.ui.main

data class SuggestionContent(
    val title: String,
    val description: String,
    val recommendations: List<String>,
    val warnings: List<String>,
    val funFact: String? = null
)

object BreedSuggestions {

    fun getSuggestion(
        species: String,
        breed: String,
        petName: String,
        category: String
    ): SuggestionContent {
        val isDog = species.lowercase().contains("perro") || 
                    species.lowercase().contains("can") || 
                    species.lowercase().contains("dog")
        
        val normBreed = breed.lowercase().trim()

        return if (isDog) {
            getDogSuggestion(normBreed, breed, petName, category)
        } else {
            getCatSuggestion(normBreed, breed, petName, category)
        }
    }

    private fun getDogSuggestion(
        normBreed: String,
        rawBreed: String,
        petName: String,
        category: String
    ): SuggestionContent {
        return when {
            // 1. Golden Retriever
            normBreed.contains("golden") || normBreed.contains("retriever") -> {
                when (category) {
                    "Plan de dieta" -> SuggestionContent(
                        title = "Nutrición Protectora Articular",
                        description = "Como Golden Retriever, $petName tiene una predisposición genética a la displasia de cadera y al aumento de peso fácil. Su dieta debe ser rigurosa y enfocada en proteger sus articulaciones.",
                        recommendations = listOf(
                            "Proporciona alimento rico en ácidos grasos Omega-3 (EPA y DHA) para reducir la inflamación articular.",
                            "Suplementa con Glucosamina y Condroitina desde una edad temprana para proteger el cartílago.",
                            "Controla las porciones estrictamente. Un Golden con sobrepeso duplica el riesgo de problemas óseos.",
                            "Divide su comida en 2 raciones diarias para evitar problemas de digestión."
                        ),
                        warnings = listOf(
                            "Evita darle sobras de comida humana, especialmente grasas o huesos cocidos.",
                            "No dejes comida a libre disposición (ad libitum); los Golden tienden a comer sin control."
                        ),
                        funFact = "Los Golden Retriever tienen una 'boca blanda', lo que significa que pueden llevar objetos en su hocico sin morderlos o dañarlos."
                    )
                    "Ejercicio" -> SuggestionContent(
                        title = "Paseo Activo y Ejercicio de Bajo Impacto",
                        description = "Los Golden Retrievers son perros deportivos con una gran cantidad de energía que debe canalizarse de forma segura para evitar la sobrecarga en sus articulaciones.",
                        recommendations = listOf(
                            "Realiza paseos de 60 a 90 minutos diarios divididos en dos sesiones.",
                            "La natación es el ejercicio perfecto para $petName: quema calorías sin desgastar sus articulaciones.",
                            "Incorpora juegos de cobrar/recuperar la pelota para saciar su instinto natural de cobro.",
                            "Dedica 15 minutos diarios a paseos de olfateo lento para estimular su mente."
                        ),
                        warnings = listOf(
                            "Evita saltos altos o giros bruscos en superficies duras antes de los 18 meses de edad.",
                            "No realices ejercicio intenso en horas de calor extremo para prevenir golpes de calor."
                        ),
                        funFact = "El ejercicio mental cansa a un Golden Retriever tanto como una caminata física. ¡Usa juguetes interactivos!"
                    )
                    "Síntomas" -> SuggestionContent(
                        title = "Prevención y Monitoreo Genético",
                        description = "Existen ciertas condiciones de salud típicas de los Golden Retrievers que debes monitorear periódicamente para un diagnóstico temprano.",
                        recommendations = listOf(
                            "Revisa sus orejas caídas semanalmente. Son muy propensos a otitis por humedad y falta de ventilación.",
                            "Palpa sus articulaciones regularmente buscando signos de rigidez al levantarse.",
                            "Monitorea su piel en busca de 'hot spots' (dermatitis húmeda), común por su denso pelaje doble.",
                            "Lleva un control semestral de su peso corporal."
                        ),
                        warnings = listOf(
                            "Si $petName cojea después de correr, no le des antiinflamatorios humanos. Llévalo al veterinario.",
                            "Presta atención a bultos en la piel. Esta raza tiene una alta incidencia de neoplasias."
                        ),
                        funFact = "Secar bien las orejas de un Golden después del baño o nadar reduce el riesgo de otitis en un 80%."
                    )
                    else -> SuggestionContent(
                        title = "Consejos de Bienestar y Vínculo",
                        description = "$petName es un perro extremadamente sociable y leal que necesita estar integrado en la dinámica familiar para gozar de buena salud mental.",
                        recommendations = listOf(
                            "Cepilla su pelaje de 2 a 3 veces por semana para retirar pelo muerto y evitar nudos dolorosos.",
                            "Trabaja la ansiedad por separación con juguetes tipo Kong rellenos y congelados.",
                            "Entrena comandos de obediencia básica diariamente; les encanta complacer y aprender.",
                            "Asegura un colchón ortopédico que alivie la presión en sus caderas durante el sueño."
                        ),
                        warnings = listOf(
                            "No lo dejes aislado en jardines o patios por largos periodos; puede deprimirse.",
                            "Nunca lo rapes en verano. Su doble capa de pelo regula su temperatura tanto del frío como del calor."
                        ),
                        funFact = "Esta raza es conocida por su 'sonrisa'. Cuando están felices, relajan los belfos simulando una sonrisa humana."
                    )
                }
            }

            // 2. Pastor Alemán
            normBreed.contains("pastor") && (normBreed.contains("alem") || normBreed.contains("german")) -> {
                when (category) {
                    "Plan de dieta" -> SuggestionContent(
                        title = "Nutrición de Alta Digestibilidad",
                        description = "Los Pastores Alemanes tienen un tracto digestivo relativamente corto y sensible, además de un alto riesgo de displasia de cadera. Requieren nutrientes muy digestibles y protectores articulares.",
                        recommendations = listOf(
                            "Elige alimento con proteínas de alta calidad (pollo, cordero o pescado) y carbohidratos de fácil digestión.",
                            "Suplementa con condroprotectores (Glucosamina) y colágeno para dar soporte a sus caderas.",
                            "Incluye prebióticos (FOS/MOS) para favorecer su flora intestinal sensible.",
                            "Aliméntalo en un plato elevado para disminuir el aire tragado al comer."
                        ),
                        warnings = listOf(
                            "MUY IMPORTANTE: No ejercites a $petName 1 hora antes ni 2 horas después de comer para evitar la mortal Torsión Gástrica.",
                            "Evita cambios bruscos de alimento; haz transiciones lentas de 7 a 10 días."
                        ),
                        funFact = "El Pastor Alemán tiene una mandíbula con una fuerza de mordida de más de 100 kg de presión."
                    )
                    "Ejercicio" -> SuggestionContent(
                        title = "Entrenamiento Físico y Mental Riguroso",
                        description = "$petName es un perro de trabajo noble y sumamente inteligente. La falta de ejercicio físico y mental puede derivar en conductas destructivas o reactividad.",
                        recommendations = listOf(
                            "Proporciona de 90 a 120 minutos de actividad diaria (caminata rápida, trote o juegos de agilidad).",
                            "Incorpora juegos de rastreo (esconder comida o juguetes) para saciar su increíble capacidad olfativa.",
                            "Realiza sesiones breves de obediencia y trucos de 10 minutos para retar su cerebro.",
                            "Permítele correr libremente en espacios seguros y cerrados para liberar tensión muscular."
                        ),
                        warnings = listOf(
                            "Evita caminatas extenuantes en superficies de concreto muy caliente.",
                            "No abuses del lanzamiento compulsivo de pelota, los giros rápidos dañan sus articulaciones traseras."
                        ),
                        funFact = "Es la tercera raza más inteligente del mundo, capaz de aprender nuevos comandos en menos de 5 repeticiones."
                    )
                    "Síntomas" -> SuggestionContent(
                        title = "Vigilancia de Caderas y Digestión",
                        description = "Debes estar alerta a los problemas de salud hereditarios del Pastor Alemán para garantizarle una excelente calidad de vida.",
                        recommendations = listOf(
                            "Observa si presenta el paso de 'conejo' (correr saltando con ambas patas traseras a la vez), signo de displasia.",
                            "Vigila la consistencia de sus heces; la diarrea crónica o flatulencias excesivas indican sensibilidad digestiva.",
                            "Presta atención si notas debilidad o falta de coordinación al caminar en su tren trasero.",
                            "Revisa periódicamente el estado de sus almohadillas y uñas traseras."
                        ),
                        warnings = listOf(
                            "Si notas que el abdomen de $petName se hincha, intenta vomitar y no puede, o saliva copiosamente, acude de inmediato a URGENCIAS veterinarias (Torsión Gástrica).",
                            "No ignores el rascado excesivo en la base de la cola, suelen padecer alergia a la picadura de pulga."
                        ),
                        funFact = "Mantener a tu Pastor Alemán delgado reduce la progresión de la displasia de cadera en más de un 50%."
                    )
                    else -> SuggestionContent(
                        title = "Consejos de Bienestar y Liderazgo Humano",
                        description = "$petName es un protector nato que requiere un vínculo de confianza firme, socialización constante y un ambiente de sueño confortable.",
                        recommendations = listOf(
                            "Cepilla su pelaje diariamente. Tienen doble capa y mudan pelo constantemente ('el pelaje de Pastor Alemán se muda dos veces al año, ¡durante 6 meses cada vez!').",
                            "Socialízalo desde cachorro con todo tipo de personas, ruidos y otros animales para evitar conductas sobreprotectoras.",
                            "Bríndale un lugar de descanso amplio y acolchado alejado de corrientes de frío para cuidar sus huesos.",
                            "Utiliza arnés antitirones con anclaje en el pecho en lugar de collar de cuello."
                        ),
                        warnings = listOf(
                            "No utilices castigos físicos o gritos; responde muchísimo mejor al refuerzo positivo y al juego.",
                            "No descuides su higiene dental. Padece una acumulación moderada de sarro."
                        ),
                        funFact = "El Pastor Alemán fue la primera raza utilizada oficialmente como perro guía para personas ciegas en la historia."
                    )
                }
            }

            // 3. Bulldog (Inglés o Francés)
            normBreed.contains("bulldog") || normBreed.contains("buldog") ||
                normBreed.replace(" ", "").contains("bulldog") ||
                normBreed.contains("frenchie") || normBreed.contains("frances") || normBreed.contains("ingles") -> {
                when (category) {
                    "Plan de dieta" -> SuggestionContent(
                        title = "Control Calórico y Antialérgico",
                        description = "Los Bulldogs son perros braquicefálicos propensos a alergias alimentarias, gases y una extrema facilidad para ganar peso, lo cual sobrecarga su delicada columna.",
                        recommendations = listOf(
                            "Elige alimentos monoproteicos (por ejemplo, salmón o pato) libres de granos comunes para evitar alergias.",
                            "Controla al gramo su ración diaria. Un Bulldog gordo sufrirá graves crisis respiratorias.",
                            "Usa platos especiales de alimentación lenta (platos con relieve) para evitar que trague aire y sufra de gases molestos.",
                            "Incluye ácidos grasos Omega 6 y 3 para proteger su sensible barrera cutánea."
                        ),
                        warnings = listOf(
                            "Nunca le des lácteos o alimentos con exceso de cereales, son detonantes de dermatitis y flatulencias.",
                            "Evita darle golosinas comerciales calóricas. Prefiere trozos pequeños de manzana sin semillas."
                        ),
                        funFact = "Debido a su estructura facial, los Bulldogs tragan más aire al comer que cualquier otra raza."
                    )
                    "Ejercicio" -> SuggestionContent(
                        title = "Actividad Moderada y Segura",
                        description = "Debido a su síndrome braquicefálico (hocico chato), $petName tiene limitada su capacidad de refrigeración. Su ejercicio debe ser corto y muy controlado.",
                        recommendations = listOf(
                            "Divide el ejercicio en 2 o 3 paseos cortos de 15 a 20 minutos al día en horas frescas.",
                            "Prefiere juegos de estimulación cognitiva en interiores (esconder juguetes o alfombras de olfato).",
                            "Camina a un ritmo lento y relajado, permitiéndole olfatear a su antojo.",
                            "Mantén sesiones de juego breves en casa sobre superficies no resbaladizas."
                        ),
                        warnings = listOf(
                            "PROHIBIDO: Ejercitarlo en días calurosos o húmedos. Son sumamente propensos a sufrir un golpe de calor letal.",
                            "Evita que suba o baje escaleras corriendo; su columna es muy propensa a hernias discales."
                        ),
                        funFact = "A muchos Bulldogs no les gusta el agua y les cuesta nadar debido a que sus cabezas son muy pesadas para su cuerpo."
                    )
                    "Síntomas" -> SuggestionContent(
                        title = "Cuidado de Pliegues y Respiración",
                        description = "La anatomía única del Bulldog exige una vigilancia diaria de sus pliegues faciales, ojos y patrón de respiración.",
                        recommendations = listOf(
                            "Revisa y limpia diariamente sus pliegues faciales y cola con toallitas antisépticas. Sécalos muy bien para evitar hongos.",
                            "Monitorea sus ojos en busca de sequedad, enrojecimiento o el 'ojo de cereza' (prolapso de la glándula del tercer párpado).",
                            "Vigila su respiración. Un jadeo excesivo, silbante o de color azulado en la lengua es emergencia médica.",
                            "Controla si presenta estornudo inverso frecuente."
                        ),
                        warnings = listOf(
                            "Si $petName ronca de manera exagerada o le cuesta respirar durmiendo, consulta al veterinario sobre una posible cirugía del paladar blando.",
                            "No uses collares de ahorque o cuello. SIEMPRE usa un arnés en forma de Y para no presionar su tráquea."
                        ),
                        funFact = "El 'estornudo inverso' parece una asfixia pero suele ser inofensivo. Tápale la nariz suavemente y acaricia su cuello para calmarlo."
                    )
                    else -> SuggestionContent(
                        title = "Higiene y Confort de Descanso",
                        description = "$petName es un compañero leal, cabezota y cariñoso que valora la comodidad del hogar y una buena siesta en un ambiente fresco.",
                        recommendations = listOf(
                            "Cepilla su pelaje una vez por semana con un guante de goma para retirar pelo muerto.",
                            "Aplica bálsamo hidratante para almohadillas y nariz (suele agrietarse con facilidad).",
                            "Mantén un ambiente interior fresco (idealmente con aire acondicionado o ventilador en días de calor).",
                            "Asegura una cama baja para que no tenga que saltar y dañar sus articulaciones."
                        ),
                        warnings = listOf(
                            "No dejes a $petName en el carro bajo ninguna circunstancia, ni siquiera con las ventanas abiertas.",
                            "No te frustres con su terquedad en el entrenamiento; utiliza premios deliciosos y sesiones cortas de 5 minutos."
                        ),
                        funFact = "Los bulldogs franceses suelen dormir boca arriba con las patas traseras estiradas, postura conocida como 'el pollo asado'."
                    )
                }
            }

            // 4. Chihuahua
            normBreed.contains("chihuahua") || normBreed.contains("chihuahueño") || normBreed.contains("toy") -> {
                when (category) {
                    "Plan de dieta" -> SuggestionContent(
                        title = "Nutrición Concentrada y Prevención de Hipoglucemia",
                        description = "Como la raza más pequeña del mundo, $petName tiene un metabolismo extremadamente rápido pero un estómago diminuto. Requiere porciones pequeñas hipercalóricas y croquetas adaptadas.",
                        recommendations = listOf(
                            "Elige croquetas de tamaño miniatura para evitar atragantamientos y favorecer la masticación.",
                            "Alimenta a $petName en 3 o 4 porciones pequeñas al día para mantener estables sus niveles de glucosa.",
                            "Busca alimentos ricos en proteínas digestibles de alta calidad para sostener su alto metabolismo.",
                            "Mantén a la mano miel o jarabe de maíz en caso de una crisis de hipoglucemia (debilidad extrema)."
                        ),
                        warnings = fontanelaWarning(petName, "dieta"),
                        funFact = "El cerebro de un Chihuahua es grande en proporción a su cuerpo, superando en ratio a la mayoría de razas."
                    )
                    "Ejercicio" -> SuggestionContent(
                        title = "Juego en Interiores y Paseos Cortos",
                        description = "Aunque pequeños, los Chihuahuas son curiosos y tienen energía activa. Sin embargo, su tamaño los hace vulnerables en el exterior.",
                        recommendations = listOf(
                            "Realiza 2 paseos diarios de 15 a 20 minutos a ritmo calmado.",
                            "Fomenta el juego activo dentro de casa con juguetes pequeños que pueda morder fácilmente.",
                            "Aprovecha para enseñarle trucos; su mente es ágil y aprende con mucha rapidez.",
                            "Permítele explorar zonas de césped seguro libres de perros grandes no controlados."
                        ),
                        warnings = listOf(
                            "Nunca lo lleves suelto. Un Chihuahua asustado puede escapar por ranuras mínimas o ser atacado por aves rapaces o perros grandes.",
                            "Evita pasearlo si la temperatura es inferior a 12°C sin la protección adecuada de un abrigo canino."
                        ),
                        funFact = "¡Los Chihuahuas pueden hacer suficiente ejercicio corriendo dentro de un apartamento promedio!"
                    )
                    "Síntomas" -> SuggestionContent(
                        title = "Cuidado de Rodillas, Tráquea y Dientes",
                        description = "Debes prestar especial atención a la fragilidad de su tráquea, sus rodillas y la rápida acumulación de sarro en su dentadura.",
                        recommendations = listOf(
                            "Monitorea si realiza un pequeño salto o cojea de una pata trasera al caminar (indica luxación de rótula).",
                            "Cepilla sus dientes 3 veces por semana; son propensos a perder piezas dentales desde jóvenes.",
                            "Presta atención si notas tos seca similar al graznido de un ganso, signo de colapso traqueal.",
                            "Vigila su fontanela (punto blando en la cabeza) si la tiene abierta de nacimiento."
                        ),
                        warnings = listOf(
                            "Bajo ninguna circunstancia uses collar de cuello para pasearlo. Usa SIEMPRE arnés de pecho para proteger su frágil tráquea.",
                            "No dejes que salte de sillones o camas altas; un mal salto puede provocarle fracturas graves de radio y cúbito."
                        ),
                        funFact = "La luxación patelar (rótula que se sale de su sitio) afecta a cerca del 30% de los Chihuahuas a lo largo de su vida."
                    )
                    else -> SuggestionContent(
                        title = "Termorregulación y Socialización Correcta",
                        description = "$petName es un perro valiente, expresivo e inteligente que tiende a apegarse a una sola persona y a sentir frío con mucha facilidad.",
                        recommendations = listOf(
                            "Proporciónale ropa abrigadora en temporadas de frío o lluvias. Su pelaje simple no los protege.",
                            "Socialízalo activamente con otros perros y humanos desde cachorro para evitar que desarrolle agresividad por miedo.",
                            "Permítele dormir en lugares cálidos (les encantan las cobijas tipo nido y enterrarse en ellas).",
                            "Trátalo como a un perro de verdad, no como a un bebé humano; esto previene conductas neuróticas o de posesión."
                        ),
                        warnings = listOf(
                            "No permitas que extraños lo acaricien bruscamente en la cabeza; sus ojos son saltones y su cráneo delicado.",
                            "No lo dejes solo en la cama o sofá si no tiene rampas seguras para descender."
                        ),
                        funFact = "Los chihuahuas adoran tomar el sol; buscarán siempre el rayo de luz solar que entra por la ventana para recostarse."
                    )
                }
            }

            // 5. Husky Siberiano
            normBreed.contains("husky") || normBreed.contains("siberian") || normBreed.contains("alaskan") || normBreed.contains("malamute") -> {
                when (category) {
                    "Plan de dieta" -> SuggestionContent(
                        title = "Alimentación de Alta Energía y Cuidado de Cinc",
                        description = "Los Huskys tienen un metabolismo muy eficiente desarrollado para recorrer largas distancias consumiendo pocos recursos. Tienen tendencia a la deficiencia de zinc y sensibilidad al exceso de carbohidratos.",
                        recommendations = listOf(
                            "Elige alimento de alta calidad con proteínas y grasas saludables (como pescado o carne roja).",
                            "Suplementa con Zinc si notas descamaciones o resequedad alrededor de su hocico y ojos.",
                            "Mantén porciones moderadas; no suelen comer de más y son capaces de autorregularse.",
                            "Asegura un buen aporte de ácidos grasos para mantener su icónico pelaje brillante e impermeable."
                        ),
                        warnings = listOf(
                            "Evita dietas cargadas de maíz o soya; su sistema digestivo de perro nórdico no las procesa de manera óptima.",
                            "No lo sobrealimentes esperando que crezca más de su peso estándar."
                        ),
                        funFact = "Los Huskys pueden correr durante horas modificando su metabolismo para no agotar sus reservas de glucógeno."
                    )
                    "Ejercicio" -> SuggestionContent(
                        title = "El Rey del Cardio y el Escape",
                        description = "$petName es un atleta nato. Su nivel de energía es masivo y requiere una vía de escape física diaria para evitar la ansiedad por frustración.",
                        recommendations = listOf(
                            "Proporciona mínimo 120 minutos de ejercicio vigoroso al día (trote, senderismo o correr en áreas amplias).",
                            "Usa juguetes de resistencia y tiro para canalizar su fuerza.",
                            "Practica paseos activos de olfateo intenso para fatigar su mente.",
                            "Si te gusta el deporte, el Canicross (correr con tu perro atado a tu cintura) es la actividad perfecta para ambos."
                        ),
                        warnings = listOf(
                            "NUNCA lo pasees sin correa en zonas abiertas; su instinto de escape y persecución de presas es incontrolable.",
                            "Evita el ejercicio intenso bajo el sol directo del mediodía. Son propensos al golpe de calor en climas templados/cálidos."
                        ),
                        funFact = "El Husky Siberiano fue criado por la tribu Chukchi para tirar de trineos ligeros en distancias increíbles a temperaturas extremas."
                    )
                    "Síntomas" -> SuggestionContent(
                        title = "Monitoreo Ocular y Cutáneo",
                        description = "A pesar de ser una raza muy rústica y fuerte, los Huskys tienen predisposiciones genéticas que debes vigilar en sus ojos y piel.",
                        recommendations = listOf(
                            "Llévalo al veterinario si notas opacidad en sus ojos; son propensos a cataratas juveniles y distrofia corneal.",
                            "Vigila descamaciones, costras o pérdida de pelo en su hocico, orejas e ingle (dermatosis respondedora a zinc).",
                            "Chequea la salud de sus caderas periódicamente.",
                            "Vigila si presenta lamido constante de patas por aburrimiento."
                        ),
                        warnings = listOf(
                            "No intentes cortar o depilar el pelo de sus orejas o almohadillas de forma casera.",
                            "Vigila su temperatura corporal si notas un jadeo excesivamente ruidoso al ejercitarse."
                        ),
                        funFact = "Los ojos azules de los Huskys se deben a una mutación genética duplicada que no influye en la calidad de su visión."
                    )
                    else -> SuggestionContent(
                        title = "Grooming del Manto Doble y Comunicación Vocal",
                        description = "$petName es un perro independiente, inteligente, extremadamente vocal y con un instinto de manada muy desarrollado.",
                        recommendations = listOf(
                            "Cepilla su pelaje diariamente con un cepillo tipo rastrillo para retirar la inmensa cantidad de lana muerta.",
                            "Asegura que tu jardín o patio tenga cercas altas (mínimo 1.8 metros) y enterradas, son escapistas profesionales.",
                            "Permítele comunicarse; su vocalización (aullidos y sonidos) es su forma natural de expresarse.",
                            "Establece límites claros desde el primer día con paciencia y refuerzo positivo. Son obstinados."
                        ),
                        warnings = listOf(
                            "NUNCA RAPE A $petName. Su doble capa de pelo es su aislante térmico natural. Si lo rapas, destruyes su capacidad de enfriarse en verano y calentarse en invierno, exponiéndolo a quemaduras solares graves.",
                            "No ignores sus aullidos por la noche; suele ser signo de aburrimiento o necesidad de compañía."
                        ),
                        funFact = "Los huskys no ladran de forma común; en su lugar, aúllan y hacen sonidos que simulan que están 'hablando' con sus dueños."
                    )
                }
            }

            // 6. Labrador Retriever
            normBreed.contains("labrador") -> {
                when (category) {
                    "Plan de dieta" -> SuggestionContent(
                        title = "Control de Saciedad y Obesidad",
                        description = "Los Labradores poseen una mutación genética común (gen POMC) que bloquea la señal de saciedad en su cerebro. Tienen un apetito voraz insaciable y una alta tendencia a la obesidad.",
                        recommendations = listOf(
                            "Mide sus porciones de alimento con una báscula gramera. No confíes en su mirada de hambre.",
                            "Usa platos con laberintos para ralentizar su ingesta y evitar la aerofagia y dilatación gástrica.",
                            "Ofrece premios bajos en calorías (zanahoria cruda o ejotes cocidos) en lugar de galletas comerciales.",
                            "Suplementa con ácidos grasos Omega-3 y Condroprotectores para proteger sus codos y caderas."
                        ),
                        warnings = listOf(
                            "Evita a toda costa dejar bolsas de comida o botes de basura a su alcance; comerá hasta enfermar.",
                            "No cedas a sus constantes peticiones de comida en la mesa."
                        ),
                        funFact = "El Labrador Retriever es el perro de asistencia y rescate más popular del mundo debido a su docilidad y gran olfato."
                    )
                    "Ejercicio" -> SuggestionContent(
                        title = "Entrenamiento Cardiovascular y Acuático",
                        description = "$petName es un perro enérgico que ama jugar, nadar e interactuar con su familia. El ejercicio regular es vital para quemar el exceso de calorías.",
                        recommendations = listOf(
                            "Garantiza mínimo 60 a 90 minutos de ejercicio diario activo.",
                            "Llévalo a nadar siempre que puedas; sus patas palmeadas lo convierten en un excelente nadador natural.",
                            "Practica juegos de búsqueda de objetos para ejercitar su concentración mental.",
                            "Fomenta paseos grupales con otros perros; son extremadamente sociables."
                        ),
                        warnings = listOf(
                            "Si tiene sobrepeso, limita los saltos y carreras intensas en pavimento para no lesionar sus ligamentos cruzados.",
                            "Limpia y seca muy bien sus canales auditivos después de nadar para evitar otitis."
                        ),
                        funFact = "Tienen una cola fuerte en forma de 'nutria' que les sirve de timón natural cuando nadan."
                    )
                    "Síntomas" -> SuggestionContent(
                        title = "Vigilancia de Ligamentos y Ojos",
                        description = "Debes vigilar sus articulaciones, oídos y su visión a medida que avanza en edad.",
                        recommendations = listOf(
                            "Monitorea si levanta una de sus patas traseras al correr; la rotura de ligamento cruzado es común en la raza.",
                            "Chequea sus ojos regularmente buscando opacidad (cataratas o atrofia progresiva de retina).",
                            "Vuela a oler sus orejas: un olor agrio o secreción oscura indica otitis activa por humedad.",
                            "Mantén un control estricto de su curva de peso mensual."
                        ),
                        warnings = listOf(
                            "Si notas letargo y debilidad repentina al correr en climas templados, detén la actividad de inmediato.",
                            "No descuides sus vacunas preventivas de leptospirosis si frecuenta lagos o estanques."
                        ),
                        funFact = "Secar las orejas de tu Labrador con una toalla suave después de cada baño o paseo al río previene el 90% de sus problemas de oído."
                    )
                    else -> SuggestionContent(
                        title = "Higiene del Manto y Estimulación Mental",
                        description = "$petName es el compañero familiar por excelencia, inteligente y sumamente devoto, que prospera con una rutina clara.",
                        recommendations = listOf(
                            "Cepilla su manto corto pero denso 2 veces por semana. Tienen una capa aceitosa impermeable que suelta mucho pelo.",
                            "Usa juguetes rellenables congelados para lidiar con su obsesión por masticar objetos.",
                            "Establece una zona cómoda para dormir que amortigüe sus articulaciones grandes.",
                            "Asegura su socialización temprana para evitar que salude de forma brusca saltando sobre las personas."
                        ),
                        warnings = listOf(
                            "No utilices champús agresivos que eliminen la grasa natural protectora de su pelaje.",
                            "Evita el aburrimiento prolongado; un Labrador aburrido puede remodelar tu jardín o masticar tus zapatos favoritos."
                        ),
                        funFact = "Los labradores nacen con membranas interdigitales en sus patas, lo que les permite caminar con facilidad sobre barro y nadar velozmente."
                    )
                }
            }

            // 7. Genérico / Mestizo / Otra Raza de Perro
            else -> {
                val displayName = if (rawBreed.lowercase().contains("otra") || rawBreed.isEmpty()) "su raza" else rawBreed
                when (category) {
                    "Plan de dieta" -> SuggestionContent(
                        title = "Nutrición Equilibrada y Personalizada",
                        description = "Para $petName ($displayName), una dieta balanceada basada en su peso real y nivel de actividad es la clave para una vida larga y libre de enfermedades clínicas.",
                        recommendations = listOf(
                            "Calcula su requerimiento calórico basado en su peso actual y nivel de actividad diaria.",
                            "Asegura que el ingrediente principal de su alimento sea proteína de origen animal (carne, pollo o pescado).",
                            "Mantén agua limpia y fresca disponible las 24 horas del día.",
                            "Utiliza premios saludables en porciones pequeñas representativas del 10% máximo de su ingesta total."
                        ),
                        warnings = listOf(
                            "Evita alimentos letales para perros: chocolate, cebolla, ajo, uvas, pasas y edulcorantes artificiales (xilitol).",
                            "No permitas que coma alimentos sazonados o grasosos de consumo humano."
                        ),
                        funFact = "El sentido del olfato de tu perro es hasta 100,000 veces más potente que el tuyo."
                    )
                    "Ejercicio" -> SuggestionContent(
                        title = "Rutina Activa y Estimulación Diaria",
                        description = "El ejercicio ayuda a $petName a liberar estrés, mantener un peso óptimo, fortalecer su corazón y prevenir problemas de comportamiento.",
                        recommendations = listOf(
                            "Realiza de 45 a 60 minutos de ejercicio diario combinando caminata, olfateo y juego activo.",
                            "Varía las rutas de paseo semanalmente para aportarle nuevos estímulos sensoriales.",
                            "Incorpora juguetes interactivos en casa para mantener su mente ágil.",
                            "Dedica 10 minutos a entrenar trucos básicos reforzando vuestro vínculo afectivo."
                        ),
                        warnings = listOf(
                            "Evita paseos en horas de calor extremo (de 11:00 am a 4:00 pm) para prevenir quemaduras en almohadillas.",
                            "No realices caminatas agotadoras si $petName no está acostumbrado físicamente; aumenta el ritmo progresivamente."
                        ),
                        funFact = "Olfatear durante 15 minutos equivale mentalmente a caminar durante 1 hora para un perro."
                    )
                    "Síntomas" -> SuggestionContent(
                        title = "Prevención y Chequeo de Salud Diario",
                        description = "Observar diariamente el comportamiento y el cuerpo de $petName te permitirá detectar a tiempo cualquier alteración física.",
                        recommendations = listOf(
                            "Chequea el color de sus encías semanalmente (deben ser rosadas; encías pálidas, amarillas o muy rojas requieren consulta).",
                            "Monitorea la consistencia y frecuencia de sus heces y orina.",
                            "Presta atención si notas cambios bruscos en su apetito o nivel de energía general.",
                            "Mantén al día su calendario de vacunas y desparasitación interna/externa."
                        ),
                        warnings = listOf(
                            "Si $petName presenta vómitos repetidos, diarrea con sangre o letargo severo, acude a urgencias veterinarias de inmediato.",
                            "Nunca lo automediques con fármacos humanos como paracetamol o ibuprofeno; son tóxicos y causan fallos orgánicos."
                        ),
                        funFact = "Un perro sano tiene una temperatura corporal normal de entre 38°C y 39.2°C, superior a la humana."
                    )
                    else -> SuggestionContent(
                        title = "Hábitos Saludables y Bienestar General",
                        description = "Garantizar una rutina consistente de descanso, higiene y cariño mantendrá a $petName equilibrado emocionalmente.",
                        recommendations = listOf(
                            "Cepilla su pelaje regularmente según su tipo de pelo para retirar suciedad y activar la circulación sanguínea.",
                            "Proporciónale una zona de descanso tranquila, limpia y alejada del frío o ruido fuerte.",
                            "Cepilla sus dientes para evitar la acumulación de sarro y el mal aliento.",
                            "Socialízalo positivamente con diferentes personas y entornos desde joven."
                        ),
                        warnings = listOf(
                            "No uses castigos físicos ni gritos; el refuerzo positivo mediante premios y caricias es la forma más efectiva de educar.",
                            "No dejes a tu perro atado o solo en espacios confinados por largos periodos."
                        ),
                        funFact = "La huella de la nariz de cada perro es única, el equivalente exacto a nuestras huellas dactilares."
                    )
                }
            }
        }
    }

    private fun getCatSuggestion(
        normBreed: String,
        rawBreed: String,
        petName: String,
        category: String
    ): SuggestionContent {
        return when {
            // 1. Siamés
            normBreed.contains("siames") || normBreed.contains("siamese") -> {
                when (category) {
                    "Plan de dieta" -> SuggestionContent(
                        title = "Proteína de Alta Calidad e Hidratación Activa",
                        description = "Los gatos Siameses son muy activos, esbeltos y propensos a problemas renales y urinarios. Su alimentación debe estar enfocada en mantener su musculatura magra y una óptima hidratación.",
                        recommendations = listOf(
                            "Elige alimento húmedo de alta calidad como base o complemento diario para asegurar la ingesta de agua.",
                            "Busca fórmulas ricas en L-carnitina para conservar su silueta esbelta y musculosa sin grasa acumulada.",
                            "Asegura un porcentaje de proteína animal superior al 40% en su comida.",
                            "Usa una fuente de agua para gatos; les encanta el agua en movimiento y estimula su bebida."
                        ),
                        warnings = listOf(
                            "Evita carbohidratos en exceso. Tienen tendencia a la diabetes si ganan peso.",
                            "No uses platos hondos y estrechos; prefieren platos anchos que no rocen sus sensibles bigotes."
                        ),
                        funFact = "El patrón de color de los Siameses ('points') se debe a un gen termosensible. Las zonas más frías de su cuerpo (orejas, patas, cola, cara) se oscurecen."
                    )
                    "Ejercicio" -> SuggestionContent(
                        title = "Juego Interactivo y Gimnasio Vertical",
                        description = "$petName es un felino sumamente enérgico, parlanchín y con una gran agilidad. Sin el estímulo físico diario, buscará trepar por tus cortinas o desarrollar estrés vocal.",
                        recommendations = listOf(
                            "Dedica 2 o 3 sesiones de 15 minutos diarios a juegos de persecución activa con varitas de plumas o punteros láser.",
                            "Instala rascadores verticales altos y repisas de pared para que escale y libere energía.",
                            "Proporciona juguetes de inteligencia (rompecabezas de comida) para retar su mente brillante.",
                            "Enséñale a pasear con arnés especial para gatos en zonas tranquilas si tiene un temperamento seguro."
                        ),
                        warnings = listOf(
                            "No realices sesiones de juego tan intensas que provoquen jadeo extremo en $petName.",
                            "Evita dejar juguetes con hilos o cordones sueltos a su alcance sin supervisión."
                        ),
                        funFact = "Los Siameses tienen un carácter muy 'perruno': son capaces de aprender a cobrar juguetes y traerlos de vuelta en la boca."
                    )
                    "Síntomas" -> SuggestionContent(
                        title = "Vigilancia Renal y Respiratoria",
                        description = "Debes estar alerta a las afecciones comunes de los felinos orientales para asegurar una detección médica oportuna.",
                        recommendations = listOf(
                            "Vigila su respiración buscando estornudos repetidos o respiración rápida con la boca abierta (frecuente en asma felina).",
                            "Chequea si bebe agua en exceso o va demasiadas veces al arenero (síntoma temprano de disfunción renal).",
                            "Revisa sus encías buscando enrojecimiento; son propensos a gingivoestomatitis crónica.",
                            "Lleva un control anual de sus niveles de creatinina y urea en sangre."
                        ),
                        warnings = listOf(
                            "Si notas que $petName intenta orinar en el arenero, se queja o no produce orina, acude de inmediato a URGENCIAS. La obstrucción urinaria es mortal en pocas horas.",
                            "Presta atención al estrabismo; algunos Siameses lo padecen congénitamente y afecta su percepción de profundidad."
                        ),
                        funFact = "El asma felina afecta con mayor frecuencia a los Siameses debido a una predisposición genética a la hiperreactividad bronquial."
                    )
                    else -> SuggestionContent(
                        title = "Bienestar Emocional y Vínculo Social",
                        description = "$petName es un felino muy cariñoso, vocal y dependiente que demanda atención y no tolera bien la soledad prolongada.",
                        recommendations = listOf(
                            "Dedica tiempo a hablarle y acariciarle. Su aullido característico es su forma de conversar contigo.",
                            "Evita dejarlo solo durante todo el día; considera tener otro compañero felino para que se acompañen.",
                            "Garantiza un rincón de descanso acolchado cerca de una ventana para que se entretenga mirando el exterior.",
                            "Cepilla su pelaje corto una vez a la semana para retirar restos y mantenerlo brillante."
                        ),
                        warnings = listOf(
                            "No castigues sus maullidos ignorándolo por completo o gritándole; suele maullar por aburrimiento o estrés.",
                            "Mantén protegidas tus ventanas con mallas de seguridad anticaídas; los gatos no siempre caen de pie."
                        ),
                        funFact = "El Siamés es una de las razas de gatos más longevas de la historia, pudiendo superar los 15 o 20 años con buenos cuidados."
                    )
                }
            }

            // 2. Persa
            normBreed.contains("persa") || normBreed.contains("persian") -> {
                when (category) {
                    "Plan de dieta" -> SuggestionContent(
                        title = "Nutrición Hairball Control y Croquetas Adaptadas",
                        description = "Los gatos Persas son braquicefálicos (hocico muy chato) y de metabolismo sedentario, con un pelaje largo y denso propenso a formar bolas de pelo. Su dieta debe facilitar la ingesta y el tránsito intestinal.",
                        recommendations = listOf(
                            "Elige alimento con croquetas con forma almendrada o de herradura, fáciles de atrapar con su lengua corta.",
                            "Usa fórmulas 'Hairball Control' con fibras naturales que ayuden a evacuar el pelo tragado por las heces.",
                            "Fomenta el consumo de alimento húmedo bajo en fósforo para proteger sus riñones del PKD (enfermedad renal poliquística).",
                            "Controla rigurosamente las calorías; son propensos a la obesidad por su estilo de vida calmado."
                        ),
                        warnings = listOf(
                            "Evita comida muy seca o dura que dificulte su prensión labial.",
                            "Nunca descuides su hidratación. Mantén recipientes de agua en múltiples habitaciones."
                        ),
                        funFact = "Los Persas tienen una estructura mandibular prognata que les hace atrapar el alimento con la parte inferior de la lengua."
                    )
                    "Ejercicio" -> SuggestionContent(
                        title = "Juego Calmado y de Bajo Impacto",
                        description = "$petName es un felino tranquilo, aristocrático y de energía baja. Aunque prefiere las siestas, necesita breves periodos de juego diario para mantener su movilidad articular.",
                        recommendations = listOf(
                            "Realiza sesiones de juego muy suaves de 5 a 10 minutos con pelotas de lana o juguetes rodantes lentos.",
                            "Usa juguetes con catnip (hierba gatera) para estimular su interés y movimiento.",
                            "Fomenta el estiramiento corporal colocando túneles de tela o cajas de cartón en el suelo.",
                            "Anímale a caminar un poco colocando su plato de comida a una distancia prudente de su zona de siesta."
                        ),
                        warnings = listOf(
                            "Evita juegos de saltos altos; su estructura ósea compacta y patas cortas no están hechas para grandes acrobacias.",
                            "Detén el juego de inmediato si notas respiración agitada o ruidos nasales fuertes."
                        ),
                        funFact = "Los gatos Persas son conocidos como 'muebles con pelo' debido a su temperamento extremadamente pacífico y calmado."
                    )
                    "Síntomas" -> SuggestionContent(
                        title = "Cuidado de Ojos, Nariz y Riñones",
                        description = "La fisonomía braquicefálica del Persa y su predisposición al riñón poliquístico requieren chequeos médicos rutinarios.",
                        recommendations = listOf(
                            "Limpia diariamente sus ojos con una gasa estéril y suero fisiológico para retirar el lagrimeo constante por conductos obstruidos.",
                            "Limpia suavemente sus fosas nasales si notas acumulación de mucosidad.",
                            "Monitorea si vomita bolas de pelo con frecuencia (más de 2 veces al mes requiere malta felina).",
                            "Chequea mediante ecografía renal la presencia de quistes (PKD) a partir del año de edad."
                        ),
                        warnings = listOf(
                            "Si notas a $petName respirar con dificultad por la boca, resguardarse en un sitio frío o dejar de comer, acude al veterinario inmediatamente.",
                            "Nunca descuides la higiene de su arenero. Al tener pelo largo, la suciedad puede adherirse y causar infecciones."
                        ),
                        funFact = "El lagrimeo de los Persas se debe a que la forma de su cráneo deprime los canales lagrimales naturales, provocando que las lágrimas se desborden."
                    )
                    else -> SuggestionContent(
                        title = "Grooming Diario y Ambiente de Paz",
                        description = "$petName requiere un cuidado estético exhaustivo y un ambiente doméstico muy sereno y predecible.",
                        recommendations = listOf(
                            "Cepilla su pelaje TODOS los días con un peine de metal de dientes anchos para evitar nudos dolorosos que requieran rapado.",
                            "Acostúmbralo al cepillado y manipulación de ojos desde cachorro mediante premios deliciosos.",
                            "Mantén un entorno silencioso; son gatos sensibles que se estresan fácilmente con el ruido o el caos.",
                            "Aplica malta felina en su pata 2 veces por semana para ayudarle a digerir el pelo."
                        ),
                        warnings = listOf(
                            "Bajo ningún concepto dejes pasar más de 3 días sin cepillarlo; los nudos en el subpelo se aprietan contra la piel y causan heridas.",
                            "No lo bañes con demasiada frecuencia a menos que uses secadores profesionales a temperatura baja."
                        ),
                        funFact = "Los gatos persas son considerados la raza de gatos más noble y antigua del mundo, habiendo sido los favoritos de la realeza europea en el siglo XIX."
                    )
                }
            }

            // 3. Maine Coon
            normBreed.contains("maine") || normBreed.contains("coon") -> {
                when (category) {
                    "Plan de dieta" -> SuggestionContent(
                        title = "Nutrición para Gigantes y Soporte de Caderas",
                        description = "$petName es un gato de tamaño gigante que madura lentamente (hasta los 4 años). Su dieta requiere un excelente aporte de condroprotectores y proteínas de alta calidad.",
                        recommendations = listOf(
                            "Elige alimento para gatos de razas grandes con croquetas XXL que estimulen la masticación activa.",
                            "Suplementa con Glucosamina y Condroitina para dar soporte a sus articulaciones grandes.",
                            "Asegura una dieta rica en ácidos grasos para mantener su exuberante pelaje semilargo.",
                            "Monitorea el peso para evitar sobrecargar sus caderas propensas a la displasia."
                        ),
                        warnings = listOf(
                            "Evita el crecimiento acelerado controlando el exceso de carbohidratos en su etapa de crecimiento.",
                            "No uses comederos pequeños; les molesta chocar sus bigotes largos contra los bordes."
                        ),
                        funFact = "Los Maine Coon son los gatos domésticos más grandes del mundo. ¡Un macho adulto puede pesar hasta 11 kg sin tener sobrepeso!"
                    )
                    "Ejercicio" -> SuggestionContent(
                        title = "Juegos de Fuerza y Agilidad Gigante",
                        description = "$petName es un felino activo, curioso y fuerte que conserva un marcado instinto cazador. Requiere juguetes de buen tamaño y retos físicos.",
                        recommendations = listOf(
                            "Proporciona rascadores de alta resistencia con bases pesadas que soporten su gran peso corporal.",
                            "Usa juguetes de gran tamaño que pueda abrazar y patear con sus patas traseras.",
                            "Dedica 20-30 minutos al día a jugar con varitas pesadas de plumas simulación presa.",
                            "Bríndale estanterías anchas en la pared reforzadas para que salte con seguridad."
                        ),
                        warnings = listOf(
                            "Evita rascadores inestables que puedan volcarse con su peso, provocándole miedo o fracturas.",
                            "No uses juguetes diminutos que pueda tragar accidentalmente dada su gran boca."
                        ),
                        funFact = "A diferencia de la mayoría de los gatos, a los Maine Coon les fascina el agua. ¡Muchos disfrutan chapotear en la ducha o grifos!"
                    )
                    "Síntomas" -> SuggestionContent(
                        title = "Monitoreo Cardíaco y Articular",
                        description = "Debido a su gran tamaño y genética, los Maine Coon tienen riesgo de padecer miocardiopatía y problemas óseos.",
                        recommendations = listOf(
                            "Solicita a tu veterinario una auscultación cardíaca minuciosa en cada chequeo rutinario buscando soplos.",
                            "Vigila si $petName muestra renuencia a saltar o rigidez al caminar, signos de displasia de cadera.",
                            "Revisa periódicamente sus encías en busca de gingivitis.",
                            "Monitorea el crecimiento y estado de las almohadillas (muchos son polidáctilos, con dedos extra)."
                        ),
                        warnings = listOf(
                            "Si $petName presenta fatiga inusual tras jugar brevemente o respira rápido al dormir, consulta urgente con un cardiólogo felino.",
                            "No ignores la cojera en sus patas traseras atribuyéndola a un golpe de juego ordinario."
                        ),
                        funFact = "La Miocardiopatía Hipertrófica (HCM) es una enfermedad cardíaca hereditaria en la raza que hoy en día puede detectarse con un test genético de ADN."
                    )
                    else -> SuggestionContent(
                        title = "Cepillado del Manto Denso y Socialización Familiar",
                        description = "$petName es un gigante bonachón, sociable, equilibrado y muy cariñoso que se lleva de maravilla con niños y otros perros.",
                        recommendations = listOf(
                            "Cepilla su pelaje 2 a 3 veces por semana con especial atención a las axilas e ingle, donde se forman nudos.",
                            "Asegura un arenero de tamaño gigante (tipo caja organizadora grande) donde quepa cómodamente.",
                            "Proporciona rascadores de sisal grueso para afilar sus grandes uñas.",
                            "Mantén agua fresca en fuentes grandes; adoran jugar con el chorro de agua antes de beber."
                        ),
                        warnings = listOf(
                            "No descuides el aseo de su densa 'cola de plumero'; a veces retiene restos de arena.",
                            "Evita cortar los hermosos 'pinceles' (mechones de pelo) de las puntas de sus orejas."
                        ),
                        funFact = "Los Maine Coon emiten un sonido muy particular llamado 'trino', una mezcla de maullido y ronroneo que usan para saludar."
                    )
                }
            }

            // 4. Genérico / Mestizo / Otro Gato
            else -> {
                val displayName = if (rawBreed.lowercase().contains("otra") || rawBreed.isEmpty()) "su raza" else rawBreed
                when (category) {
                    "Plan de dieta" -> SuggestionContent(
                        title = "Nutrición Húmeda y Prevención de Cristales",
                        description = "Para $petName ($displayName), la combinación de alimento seco y húmedo es fundamental para prevenir la deshidratación crónica común en felinos y proteger su sistema urinario.",
                        recommendations = listOf(
                            "Combina croquetas secas con alimento húmedo (sobres o latas) diariamente.",
                            "Asegura que el alimento sea alto en proteínas de origen animal y libre de exceso de harinas de maíz.",
                            "Coloca varios platos de agua fresca en zonas tranquilas, alejadas de su arenero y comedero.",
                            "Usa platos anchos y poco profundos para no estresar sus bigotes sensibles."
                        ),
                        warnings = listOf(
                            "PROHIBIDO: Darle leche de vaca; los gatos adultos son intolerantes a la lactosa y les provoca graves diarreas.",
                            "Evita darle embutidos humanos por su alto contenido de sodio perjudicial para sus riñones."
                        ),
                        funFact = "Los gatos obtienen la mayor parte del agua de sus presas en estado salvaje, por lo que tienen un bajo instinto de sed natural y necesitan alimento húmedo."
                    )
                    "Ejercicio" -> SuggestionContent(
                        title = "Instinto Cazador y Enriquecimiento Ambiental",
                        description = "El juego diario ayuda a $petName a simular la secuencia de caza (acechar, perseguir, atrapar) previniendo el aburrimiento y la obesidad.",
                        recommendations = listOf(
                            "Dedica 2 sesiones de juego al día de 10 a 15 minutos con cañas de pescar o juguetes móviles.",
                            "Coloca rascadores en las zonas donde $petName suele descansar o arañar.",
                            "Aprovecha las cajas de cartón; son excelentes juguetes interactivos y zonas de calma para ellos.",
                            "Coloca estantes o torres de escalada para aportarle una visión del entorno desde las alturas."
                        ),
                        warnings = listOf(
                            "Evita el uso exclusivo del puntero láser. Si juegas con láser, finaliza SIEMPRE la sesión permitiéndole atrapar un juguete físico para evitar la frustración cognitiva.",
                            "No uses tus manos o pies directamente para jugar con él; enséñale que solo se muerden los juguetes."
                        ),
                        funFact = "Los gatos pueden realizar saltos verticales de hasta 5 o 6 veces su propia altura corporal."
                    )
                    "Síntomas" -> SuggestionContent(
                        title = "Salud Silenciosa y Monitoreo Urinario",
                        description = "Los gatos son expertos en ocultar el dolor físico y la enfermedad. Debes estar muy atento a sutiles cambios en sus hábitos de arenero e higiene.",
                        recommendations = listOf(
                            "Vigila diariamente que orine y defeque en cantidad y consistencia normal.",
                            "Monitorea el brillo y densidad de su pelo; un pelaje opaco, erizado o sucio es signo de malestar o dolor.",
                            "Revisa si se aísla o se esconde en rincones inusuales.",
                            "Chequea su boca buscando encías rojas o mal aliento severo."
                        ),
                        warnings = listOf(
                            "Si notas que $petName va al arenero repetidas veces, llora, se lame la zona genital o no puede orinar, llévalo de EMERGENCIA al veterinario (riesgo de obstrucción uretral).",
                            "Nunca le administres paracetamol, ibuprofeno o aspirina; una dosis mínima de estos medicamentos humanos es mortal para un gato."
                        ),
                        funFact = "El ronroneo de los gatos no solo expresa felicidad; también lo utilizan como mecanismo de autocuración para aliviar el dolor físico y calmarse."
                    )
                    else -> SuggestionContent(
                        title = "Hábitos Higiénicos y Rutina de Confort",
                        description = "Garantizar un arenero impecable y zonas tranquilas de descanso mantendrá a $petName libre de estrés y conductas inadecuadas.",
                        recommendations = listOf(
                            "Limpia el arenero diariamente retirando aglomerados. Los gatos detestan usar baños sucios.",
                            "Cepilla su pelaje 1 o 2 veces por semana para retirar pelo muerto y estrechar lazos afectivos.",
                            "Proporciónale una zona de descanso cálida, alta y alejada del tránsito ruidoso de la casa.",
                            "Mantén protegidas todas las ventanas con mallas anticaídas de alta calidad."
                        ),
                        warnings = listOf(
                            "No utilices castigos, gritos o rociadores de agua; dañan el vínculo de confianza y aumentan su estrés.",
                            "Evita cambiar constantemente de lugar sus recursos (platos, arenero, rascadores)."
                        ),
                        funFact = "Los gatos dedican entre el 30% y el 50% de su día a acicalarse y mantener limpio su pelaje."
                    )
                }
            }
        }
    }

    private fun fontanelaWarning(petName: String, context: String): List<String> {
        return if (context == "dieta") {
            listOf(
                "Evita sobrealimentarlo; el exceso de peso ejerce presión sobre sus delicadas articulaciones y rodillas.",
                "No uses recipientes de comida de bordes altos; prefiere platos llanos antideslizantes."
            )
        } else {
            listOf(
                "SIEMPRE usa arnés de pecho en lugar de collar de cuello para evitar el colapso traqueal.",
                "Evita que salte desde alturas superiores a 40 cm para proteger su columna y articulaciones."
            )
        }
    }
}
