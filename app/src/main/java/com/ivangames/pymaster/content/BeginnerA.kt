package com.ivangames.pymaster.content

import com.ivangames.pymaster.domain.Difficulty

/** Курс «Python — начальный уровень», уроки 13–18. */
internal val beginnerPartA: List<LessonBundle> = listOf(

    lesson(
        course = "beginner",
        number = 13,
        title = "Логические операторы",
        summary = "and, or и not: соединяем условия",
        simple = """
            and означает «и», or означает «или», not означает «наоборот».
            С их помощью можно проверять сразу несколько условий.
        """,
        theory = listOf(
            text("""
                and даёт True, только если оба условия истинны. or даёт True, если истинно
                хотя бы одно из условий. not меняет значение на противоположное.
            """),
            code("""
                age = 20
                has_ticket = True
                print(age >= 18 and has_ticket)
                print(age < 10 or has_ticket)
                print(not has_ticket)
            """),
            text("""
                Python вычисляет условия слева направо и может остановиться раньше,
                если результат уже понятен. Поэтому сложные условия лучше писать аккуратно.
            """),
            tip("""
                Скобки помогают читать сложные условия: (a > 0) and (b > 0) понятнее,
                чем a > 0 and b > 0 без них.
            """),
        ),
        example = example(
            """
            temperature = 22
            is_sunny = True
            if temperature > 18 and is_sunny:
                print("Идём на прогулку")
            if temperature < 0 or not is_sunny:
                print("Лучше остаться дома")
            """,
            "and: оба условия верны, поэтому блок выполняется.",
            "or: оба условия ложны, поэтому блок пропускается.",
            "not превращает True в False и наоборот.",
            output = "Идём на прогулку",
        ),
        task = task(
            title = "Пускаем в кино",
            condition = """
                Создай переменные age (число) и has_ticket (True или False).
                Выведи Пускаем, если age больше или равно 16 и has_ticket равно True.
                Иначе выведи Не пускаем. Используй and, if и else.
            """,
            difficulty = Difficulty.MEDIUM,
            starter = """
                age = 17
                has_ticket = True
                # Напиши проверку ниже
            """,
            hint = """
                Соедини два условия словом and внутри if.
                Тексты для вывода помещаются в блоки if и else.
            """,
            solution = """
                age = 17
                has_ticket = True
                if age >= 16 and has_ticket:
                    print("Пускаем")
                else:
                    print("Не пускаем")
            """,
            checks = listOf(
                expect(
                    """if\s+age\s*>=\s*16\s+and\s+has_ticket\s*:""",
                    "Условие должно выглядеть так: if age >= 16 and has_ticket:",
                ),
                expect("""else\s*:""", "Добавь блок else для случая, когда пускать нельзя"),
                expect("""print\(\s*["']Пускаем["']\s*\)""", "Выведи текст Пускаем"),
                expect(
                    """print\(\s*["']Не пускаем["']\s*\)""",
                    "Выведи текст Не пускаем в блоке else",
                ),
            ),
        ),
    ),

    lesson(
        course = "beginner",
        number = 14,
        title = "Цикл for",
        summary = "Повторяем действие для каждого элемента",
        simple = """
            Цикл for берёт по очереди каждый элемент набора
            и выполняет для него одни и те же команды.
        """,
        theory = listOf(
            text("""
                Цикл for перебирает элементы: символы строки, элементы списка или числа
                из диапазона. Переменная цикла на каждом шаге получает следующее значение.
            """),
            code("""
                for fruit in ["яблоко", "груша", "слива"]:
                    print(fruit)
            """),
            text("""
                Команды внутри цикла пишутся с отступом. Всё, что стоит с отступом,
                повторяется на каждом шаге. Команда без отступа выполнится один раз после цикла.
            """),
            tip("""
                Переменную цикла можно назвать как угодно: item, letter, i.
                Главное, чтобы имя объясняло, что в ней лежит.
            """),
        ),
        example = example(
            """
            for letter in "Python":
                print(letter)
            print("Готово")
            """,
            "Цикл берёт по очереди каждый символ строки Python.",
            "Переменная letter на каждом шаге содержит новую букву.",
            "Команда print(letter) повторяется шесть раз, по одному разу на каждую букву.",
            "Строка с текстом Готово стоит без отступа, поэтому выполняется один раз после цикла.",
            output = """
                P
                y
                t
                h
                o
                n
                Готово
            """,
        ),
        task = task(
            title = "Сумма чисел в списке",
            condition = """
                Создай список numbers = [3, 5, 7]. Перед циклом задай total = 0.
                С помощью for сложи все числа в переменную total и выведи total.
            """,
            difficulty = Difficulty.MEDIUM,
            starter = """
                numbers = [3, 5, 7]
                # Посчитай сумму с помощью цикла for
            """,
            hint = """
                Переменная total накапливает сумму. На каждом шаге цикла
                прибавляй к ней текущее число: total = total + number.
            """,
            solution = """
                numbers = [3, 5, 7]
                total = 0
                for number in numbers:
                    total = total + number
                print(total)
            """,
            checks = listOf(
                expect("""for\s+\w+\s+in\s+numbers\s*:""", "Используй цикл вида: for элемент in numbers:"),
                expect("""total\s*=\s*0""", "Перед циклом задай total = 0"),
                expect(
                    """total\s*=\s*total\s*\+\s*\w+|total\s*\+=\s*\w+""",
                    "На каждом шаге прибавляй текущий элемент к total",
                ),
                expect("""print\(\s*total\s*\)""", "Выведи результат командой print(total)"),
            ),
        ),
    ),

    lesson(
        course = "beginner",
        number = 15,
        title = "Цикл while",
        summary = "Повторяем, пока условие остаётся истинным",
        simple = """
            Цикл while работает, пока условие истинно.
            Как только условие становится ложным, цикл заканчивается.
        """,
        theory = listOf(
            text("""
                В цикле while заранее неизвестно, сколько будет повторов. Главное — менять
                переменную внутри цикла, иначе условие никогда не станет ложным.
            """),
            code("""
                count = 3
                while count > 0:
                    print(count)
                    count = count - 1
                print("Старт!")
            """),
            text("""
                Если условие всегда истинно, цикл крутится бесконечно. Такой цикл называют
                бесконечным: остановить его можно, только закрыв программу.
            """),
            tip("""
                Прежде чем писать while, спроси себя: что меняется на каждом шаге,
                чтобы цикл когда-нибудь остановился?
            """),
        ),
        example = example(
            """
            energy = 3
            while energy > 0:
                print("Энергия:", energy)
                energy = energy - 1
            print("Заряд закончился")
            """,
            "Пока energy больше нуля, тело цикла выполняется.",
            "energy уменьшается на 1 на каждом шаге, поэтому условие рано или поздно станет ложным.",
            "Когда energy становится равным нулю, цикл останавливается.",
            output = """
                Энергия: 3
                Энергия: 2
                Энергия: 1
                Заряд закончился
            """,
        ),
        task = task(
            title = "Обратный отсчёт",
            condition = """
                Создай переменную countdown = 5. С помощью while выведи числа от 5 до 1,
                уменьшая countdown на 1 на каждом шаге. В конце выведи Пуск!
            """,
            difficulty = Difficulty.EASY,
            starter = """
                countdown = 5
                # Выведи обратный отсчёт с помощью while
            """,
            hint = """
                Условие countdown > 0 остановит цикл. Внутри цикла уменьши countdown на 1,
                иначе цикл никогда не закончится.
            """,
            solution = """
                countdown = 5
                while countdown > 0:
                    print(countdown)
                    countdown = countdown - 1
                print("Пуск!")
            """,
            checks = listOf(
                expect("""while\s+countdown\s*>\s*0\s*:""", "Используй цикл: while countdown > 0:"),
                expect(
                    """countdown\s*=\s*countdown\s*-\s*1|countdown\s*-=\s*1""",
                    "Уменьшай countdown на 1 внутри цикла",
                ),
                expect("""print\(\s*["']Пуск!["']\s*\)""", "После цикла выведи текст Пуск!"),
            ),
        ),
    ),

    lesson(
        course = "beginner",
        number = 16,
        title = "Функция range()",
        summary = "Диапазоны чисел для циклов",
        simple = """
            range() создаёт последовательность чисел. Её удобно использовать в цикле for,
            когда нужно повторить действие заданное количество раз.
        """,
        theory = listOf(
            text("""
                range(5) даёт числа от 0 до 4: правая граница не входит в диапазон.
                range(1, 6) даёт числа от 1 до 5. Третий параметр задаёт шаг.
            """),
            code("""
                for i in range(3):
                    print(i)
                for n in range(2, 11, 2):
                    print(n)
            """),
            text("""
                Счёт в программировании обычно начинается с нуля. Так удобнее работать
                со списками, о которых мы скоро поговорим.
            """),
            tip("""
                range() не создаёт огромный список в памяти, а выдаёт числа по одному.
                Поэтому range(1000000) не занимает много места.
            """),
        ),
        example = example(
            """
            for step in range(1, 4):
                print("Шаг", step)
            for even in range(0, 7, 2):
                print(even)
            """,
            "range(1, 4) даёт числа 1, 2 и 3. Число 4 уже не входит.",
            "Цикл выводит слово Шаг и номер шага.",
            "range(0, 7, 2) идёт с шагом 2: 0, 2, 4, 6.",
            output = """
                Шаг 1
                Шаг 2
                Шаг 3
                0
                2
                4
                6
            """,
        ),
        task = task(
            title = "Квадраты чисел",
            condition = """
                С помощью for и range(1, 6) выведи квадраты чисел от 1 до 5,
                каждое на отдельной строке: 1, 4, 9, 16, 25.
            """,
            difficulty = Difficulty.EASY,
            starter = """
                # Выведи квадраты чисел от 1 до 5
            """,
            hint = """
                range(1, 6) даёт числа от 1 до 5.
                Квадрат получается умножением числа на само себя.
            """,
            solution = """
                for number in range(1, 6):
                    print(number * number)
            """,
            checks = listOf(
                expect(
                    """for\s+\w+\s+in\s+range\(\s*1\s*,\s*6\s*\)\s*:""",
                    "Используй цикл for с range(1, 6)",
                ),
                expect(
                    """print\(\s*\w+\s*\*\s*\w+\s*\)|print\(\s*\w+\s*\*\*\s*2\s*\)""",
                    "Выведи квадрат: умножь число само на себя, например print(number * number)",
                ),
            ),
        ),
    ),

    lesson(
        course = "beginner",
        number = 17,
        title = "break и continue",
        summary = "Досрочно выходим из цикла или пропускаем шаг",
        simple = """
            break означает «стоп, выходим из цикла».
            continue означает «пропусти этот шаг и иди дальше».
        """,
        theory = listOf(
            text("""
                Иногда цикл нужно прервать раньше времени, например когда нужное значение
                уже найдено. Для этого используется break.
            """),
            code("""
                for number in range(10):
                    if number == 4:
                        break
                    print(number)
            """),
            text("""
                continue пропускает текущий шаг, но цикл продолжает работу.
                Например, так можно пропустить чётные числа.
            """),
            code("""
                for number in range(5):
                    if number % 2 == 0:
                        continue
                    print(number)
            """),
            tip("""
                break и continue работают только внутри цикла.
                Вне цикла использовать их нельзя.
            """),
        ),
        example = example(
            """
            for number in range(1, 8):
                if number == 3:
                    continue
                if number == 6:
                    break
                print(number)
            """,
            "Когда number равен 3, continue пропускает вывод и переходит к следующему числу.",
            "Когда number равен 6, break полностью останавливает цикл.",
            "Остальные числа выводятся по очереди.",
            output = """
                1
                2
                4
                5
            """,
        ),
        task = task(
            title = "Первое кратное семи",
            condition = """
                С помощью for и range(1, 50) найди первое число, которое делится на 7 без остатка.
                Выведи его и останови цикл командой break.
            """,
            difficulty = Difficulty.MEDIUM,
            starter = """
                # Найди первое число, которое делится на 7
            """,
            hint = """
                Делимость на 7 проверяется условием number % 7 == 0.
                Когда число найдено, выведи его и вызови break.
            """,
            solution = """
                for number in range(1, 50):
                    if number % 7 == 0:
                        print(number)
                        break
            """,
            checks = listOf(
                expect("""for\s+\w+\s+in\s+range\(""", "Используй цикл for с функцией range()"),
                expect("""%\s*7\s*==\s*0""", "Проверь делимость на 7: number % 7 == 0"),
                expect("""\bbreak\b""", "Останови цикл командой break, когда число найдено"),
                expect("""print\(\s*\w+\s*\)""", "Выведи найденное число командой print()"),
            ),
        ),
    ),

    lesson(
        course = "beginner",
        number = 18,
        title = "Списки",
        summary = "Храним много значений в одной переменной",
        simple = """
            Список — это упорядоченный набор значений в одной переменной.
            Элементы нумеруются с нуля, а список можно менять: добавлять и удалять.
        """,
        theory = listOf(
            text("""
                Список создаётся квадратными скобками, элементы разделяются запятыми.
                Номера элементов называются индексами и начинаются с нуля:
                у первого элемента индекс 0, у второго 1 и так далее.
            """),
            code("""
                colors = ["красный", "синий", "зелёный"]
                print(colors[0])
                print(colors[-1])
                print(len(colors))
            """),
            text("""
                Добавлять элементы помогает метод append(), а удалять — метод remove().
                Методы вызываются через точку после имени списка.
            """),
            code("""
                colors.append("жёлтый")
                colors.remove("синий")
                print(colors)
            """),
            tip("""
                Индекс -1 берёт последний элемент, -2 — предпоследний. Это очень удобно.
            """),
        ),
        example = example(
            """
            fruits = ["яблоко", "банан"]
            fruits.append("киви")
            print(fruits)
            print(fruits[1])
            print("Всего:", len(fruits))
            """,
            "Список создан с двумя элементами.",
            "append() добавляет новый элемент в конец списка.",
            "fruits[1] берёт элемент с индексом 1, то есть второй по порядку.",
            "len() возвращает количество элементов в списке.",
            output = """
                ['яблоко', 'банан', 'киви']
                банан
                Всего: 3
            """,
        ),
        task = task(
            title = "Список оценок",
            condition = """
                Создай список grades = [4, 5, 3]. Добавь в конец оценку 5 с помощью append()
                и выведи весь список командой print(grades).
            """,
            difficulty = Difficulty.EASY,
            starter = """
                grades = [4, 5, 3]
                # Добавь оценку 5 и выведи список
            """,
            hint = """
                append() добавляет элемент в конец списка.
                Вызов выглядит так: grades.append(5)
            """,
            solution = """
                grades = [4, 5, 3]
                grades.append(5)
                print(grades)
            """,
            checks = listOf(
                expect(
                    """grades\s*=\s*\[\s*4\s*,\s*5\s*,\s*3\s*\]""",
                    "Создай список grades = [4, 5, 3]",
                ),
                expect("""grades\.append\(\s*5\s*\)""", "Добавь оценку командой grades.append(5)"),
                expect("""print\(\s*grades\s*\)""", "Выведи список командой print(grades)"),
            ),
        ),
    ),
)
