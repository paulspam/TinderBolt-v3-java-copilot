package com.javarush.telegram;

import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.objects.*;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

import java.util.ArrayList;
import java.util.List;

public class TinderBoltAppVova extends MultiSessionTelegramBot {
    public static final String TELEGRAM_BOT_NAME = "javatebderbot"; //TODO: додай ім'я бота в лапках
    public static final String TELEGRAM_BOT_TOKEN = "8191957596:AAFisrcG6zuIryERRqb3G4Pc12FRBlbv0Aw"; //TODO: додай токен бота в лапках
    public static final String OPEN_AI_TOKEN = "gpt:9G2fLw3y0Qy1Oaij9OcdJFkblB3TIjzup1NwuSFLYZIk1Vf1"; //TODO: додай токен ChatGPT у лапках
    public DialogMode mode = DialogMode.MAIN;
    private List<String> chat;
    private UserInfo myInfo;
    private UserInfo personInfo;
    private int questionNumber;

    public ChatGPTService gptService = new ChatGPTService(OPEN_AI_TOKEN);

    public TinderBoltAppVova() {
        super(TELEGRAM_BOT_NAME, TELEGRAM_BOT_TOKEN);
    }

    @Override
    public void onUpdateEventReceived(Update update) {
        //TODO: основний функціонал бота будемо писати тут
        String message = getMessageText();

        switch (message){
            case "/start" -> {
                mode = DialogMode.MAIN;

                showMainMenu(
                        "головне меню бота", "/start",
                        "генерація Tinder-профілю \uD83D\uDE0E", "/profile",
                        "повідомлення для знайомства \uD83E\uDD70", "/opener",
                        "листування від вашого імені \uD83D\uDE08", "/message",
                        "листування із зірками \uD83D\uDD25", "/date",
                        "поставити запитання чату GPT \uD83E\uDDE0", "/gpt"
                );

                String menu = loadMessage("main");
                sendTextMessage(menu);
                sendPhotoMessage("main");

                return;
            }

            case "/gpt" -> {
                mode = DialogMode.GPT;

                String gptMessage = loadMessage("gpt");
                sendTextMessage(gptMessage);
                sendPhotoMessage("gpt");

                return;
            }

            case "/date" -> {
                mode = DialogMode.DATE;

                sendPhotoMessage("date");
                String dateMessage = loadMessage("date");
                sendTextButtonsMessage(dateMessage,
                        "Аріана Гранде \uD83D\uDD25", "date_grande",
                        "Марго Роббі \uD83D\uDD25\uD83D\uDD25", "date_robbie",
                        "Зендея \uD83D\uDD25\uD83D\uDD25\uD83D\uDD25", "date_zendaya",
                        "Райан Гослінг \uD83D\uDE0E", "date_gosling",
                        "Том Харді \uD83D\uDE0E\uD83D\uDE0E", "date_hardy");

                return;
            }

            case "/message" -> {
                mode = DialogMode.MESSAGE;

                sendPhotoMessage("message");
                String gptMessageHelper = loadMessage("message");
                sendTextButtonsMessage(gptMessageHelper,
                        "Наступне повідомлення","message_next",
                        "Запросити на побачення","message_date");
                chat = new ArrayList<>();

                return;
            }

            case "/profile" -> {
                mode = DialogMode.PROFILE;

                sendPhotoMessage("profile");
                String profileMessage = loadMessage("profile");
                sendTextMessage(profileMessage);

                myInfo = new UserInfo();
                questionNumber = 1;
                sendTextMessage("Ведіть ім'я");

                return;
            }

            case "/opener" -> {
                mode = DialogMode.OPENER;
                sendPhotoMessage("opener");
                String openerMessage = loadMessage("opener");
                sendTextMessage(openerMessage);

                personInfo = new UserInfo();
                questionNumber = 1;
                sendTextMessage("Ведіть ім'я");

                return;
            }
        }

        switch (mode) {
            case GPT -> {
                String prompt = loadPrompt("gpt");
                Message msg = sendTextMessage("Зачекайте");
                String answer = gptService.sendMessage(prompt, message);
                updateTextMessage(msg, answer);
            }

            case DATE -> {
                String query = getCallbackQueryButtonKey();

                if (query.startsWith("date_")) {
                    sendPhotoMessage(query);

                    String prompt = loadPrompt(query);
                    gptService.setPrompt(prompt);

                    return;
                }

                Message msg = sendTextMessage("Зачекайте");
                String answer = gptService.addMessage(message);
                updateTextMessage(msg, answer);
            }

            case MESSAGE -> {
                String query = getCallbackQueryButtonKey();

                if (query.startsWith("message_")) {
                    String prompt = loadPrompt(query);
                    String history = String.join("/n/n", chat);
                    Message msg = sendTextMessage("Зачекайте");
                    String answer = gptService.sendMessage(prompt, history);
                    updateTextMessage(msg, answer);
                }
                chat.add(message);
            }

            case PROFILE -> {
                if (questionNumber <= 6) {
                    askQuestion(message, myInfo, "profile");
                }
            }

            case OPENER -> {
                if (questionNumber <= 6) {
                    askQuestion(message,  personInfo,  "opener");
                }
            }
        }
    }

    private void askQuestion (String message, UserInfo user, String profileName) {
        switch (questionNumber) {
            case 1 -> {
                user.name = message;
                questionNumber = 2;
                sendTextMessage("Введіть вік");
                return;
            }
            case 2 -> {
                user.age = message;
                questionNumber = 3;
                sendTextMessage("Введіть місто");
                return;
            }
            case 3 -> {
                user.city = message;
                questionNumber = 4;
                sendTextMessage("Введіть професію");
                return;
            }
            case 4 -> {
                user.occupation = message;
                questionNumber = 5;
                sendTextMessage("Введіть хобі?");
                return;
            }
            case 5 -> {
                user.hobby = message;
                questionNumber = 6;
                sendTextMessage("Введіть цілі для знайомства");
                return;
            }
            case 6 -> {
                user.goals = message;

                String prompt = loadPrompt(profileName);
                Message msg = sendTextMessage("Зачекайте");
                String answer = gptService.sendMessage(prompt, user.toString());
                updateTextMessage(msg, answer);

                return;
            }
        }
    }

    public static void main(String[] args) throws TelegramApiException {
        TelegramBotsApi telegramBotsApi = new TelegramBotsApi(DefaultBotSession.class);
        telegramBotsApi.registerBot(new TinderBoltApp());
    }
}