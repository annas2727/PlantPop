    package com.example.dig4634.plantpop;

    import android.animation.ValueAnimator;
    import android.annotation.SuppressLint;
    import android.content.Intent;
    import android.content.res.ColorStateList;
    import android.graphics.Bitmap;
    import android.graphics.BitmapFactory;
    import android.graphics.Canvas;
    import android.graphics.Color;
    import android.graphics.Paint;
    import android.graphics.Rect;
    import android.hardware.Sensor;
    import android.hardware.SensorEvent;
    import android.hardware.SensorEventListener;
    import android.hardware.SensorManager;
    import android.os.Bundle;
    import android.view.SurfaceHolder;
    import android.view.SurfaceView;
    import android.view.animation.LinearInterpolator;
    import android.widget.ImageView;
    import android.widget.ProgressBar;
    import android.widget.TextView;

    import androidx.annotation.NonNull;
    import androidx.appcompat.app.AppCompatActivity;


    import java.util.ArrayList;
    import java.util.List;

    public class LevelActivity extends AppCompatActivity implements SurfaceHolder.Callback {

        private ProgressBar progressBar;
        private ImageView star1;
        private ImageView star2;
        private ImageView star3;
        private SurfaceView gameBoard;
        private SurfaceHolder holder;
        private TextView scoreText;
        private TextView movesText;
        private TextView levelText;
        private int score = 0;
        private int startingMoves = 15;
        private int moves = startingMoves;
        private int[] scores = {300, 500, 700, 900, 1100, 1300, 1500, 1700, 1900, 2100};
        private int maxScore;
        private int level;
        private int rowCount = 8;
        private int columnCount = 8;
        private int tileSize = 100;
        private int[][] board;
        private Bitmap[] flowerBitmaps;
        private Bitmap tulip;
        private int selectedRow = -1;
        private int selectedCol = -1;
        private boolean isAnimating = false;
        private int seedSpawned = 0;
        private boolean seedFalling = false;
        private float seedX, seedY;
        private int seedColumn;
        private SensorManager sensorManager;
        private float accelCurrent;
        private float accelLast;
        private float shakeThreshold = 5f;
        private boolean tulipGrown = false;
        private float tulipX = 0, tulipY = 0;

        @SuppressLint("ClickableViewAccessibility")
        @Override
        protected void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            setContentView(R.layout.activity_level);
            gameBoard = findViewById(R.id.gameBoard);
            holder = gameBoard.getHolder();
            holder.addCallback(this);

            gameBoard.setZOrderOnTop(true);
            holder.setFormat(android.graphics.PixelFormat.TRANSLUCENT);

            scoreText = findViewById(R.id.score);
            movesText = findViewById(R.id.moves);
            levelText = findViewById(R.id.level);
            level = getIntent().getIntExtra("LEVEL_NUMBER", 1);
            levelText.setText("Level " + level);

            maxScore = scores[level - 1];
            progressBar = findViewById(R.id.progressBar);
            progressBar.setMax(maxScore);

            gameBoard = findViewById(R.id.gameBoard);
            holder = gameBoard.getHolder();
            holder.addCallback(this);

            flowerBitmaps = new Bitmap[6];
            flowerBitmaps[0] = BitmapFactory.decodeResource(getResources(), R.drawable.flower1);
            flowerBitmaps[1] = BitmapFactory.decodeResource(getResources(), R.drawable.flower2);
            flowerBitmaps[2] = BitmapFactory.decodeResource(getResources(), R.drawable.flower3);
            flowerBitmaps[3] = BitmapFactory.decodeResource(getResources(), R.drawable.flower4);
            flowerBitmaps[4] = BitmapFactory.decodeResource(getResources(), R.drawable.flower5);
            flowerBitmaps[5] = BitmapFactory.decodeResource(getResources(), R.drawable.seed);
            tulip = BitmapFactory.decodeResource(getResources(), R.drawable.tulip);

            for (int i = 0; i < flowerBitmaps.length; i++) {
                flowerBitmaps[i] = Bitmap.createScaledBitmap(flowerBitmaps[i], tileSize, tileSize, false);
            }

            //tulip = Bitmap.createScaledBitmap(tulip, 500, 500, false);

            star1 = findViewById(R.id.star1);
            star2 = findViewById(R.id.star2);
            star3 = findViewById(R.id.star3);

            //initialize board
            board = new int[rowCount][columnCount];
            for (int r = 0; r < rowCount; r++) {
                for (int c = 0; c < columnCount; c++) {
                    int newValue;
                    do {
                        newValue = (int) (Math.random() * (flowerBitmaps.length - 1)); //accounts for seed
                    } while (
                            (c >= 2 && board[r][c - 1] == newValue && board[r][c - 2] == newValue) || // horizontal check
                                    (r >= 2 && board[r - 1][c] == newValue && board[r - 2][c] == newValue)    // vertical check
                    );
                    board[r][c] = newValue;
                }
            }

            progressBar.setProgress(score);
            updateScore(score);

            gameBoard.setOnTouchListener((v, event) -> {
                int x = (int) event.getX();
                int y = (int) event.getY();

                int col = x / tileSize;
                int row = y / tileSize;

                handleTileTouch(row, col);

                return true;
            });

            sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
            Sensor accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            sensorManager.registerListener(new SensorEventListener() {
                @Override
                public void onSensorChanged(SensorEvent event) {
                    float x = event.values[0];
                    float y = event.values[1];
                    float z = event.values[2];

                    accelLast = accelCurrent;
                    accelCurrent = (float) Math.sqrt(x*x + y*y + z*z);
                    float delta = accelCurrent - accelLast;

                    if (delta > shakeThreshold && seedFalling) {
                        runOnUiThread(() -> {
                            isAnimating = true;
                            board[rowCount - 1][seedColumn] = -1;
                            animateSeedFall(() -> isAnimating = false);
                        });
                    }
                }

                @Override
                public void onAccuracyChanged(Sensor sensor, int accuracy) {}
            }, accelerometer, SensorManager.SENSOR_DELAY_UI);
        }

        private void swapAnimation(int selectedRow, int SelectedCol, int row, int col, Runnable onComplete) {
            new Thread(() -> {
                int frames = 10;
                float dx = (col - SelectedCol) * tileSize / (float) frames;
                float dy = (row - selectedRow) * tileSize / (float) frames;

                for (int i = 0; i < frames; i++) {
                    Canvas canvas = holder.lockCanvas();
                    if (canvas == null) break;

                    Paint tilePaint = new Paint();
                    tilePaint.setColor(Color.WHITE);
                    canvas.drawRect(0,0, canvas.getWidth(), canvas.getWidth(), tilePaint);

                    for (int r = 0; r < rowCount; r++) {
                        for (int c = 0; c < columnCount; c++) {
                            if ((r == selectedRow && c == selectedCol) || (r == row && c == col)) {
                                continue; // dont draw animated tiles
                            }
                            canvas.drawBitmap(flowerBitmaps[board[r][c]], c * tileSize, r * tileSize, null);
                        }
                    }
                    canvas.drawBitmap(flowerBitmaps[board[selectedRow][selectedCol]],
                            selectedCol * tileSize + dx * i,
                            selectedRow* tileSize + dy * i, null);

                    canvas.drawBitmap(flowerBitmaps[board[row][col]],
                            col * tileSize - dx * i,
                            row * tileSize - dy * i, null);

                    holder.unlockCanvasAndPost(canvas);
                    try { Thread.sleep(16); } catch (InterruptedException ignored) {}
                }

                // Finally swap them in the board array
                swapTiles(selectedRow, selectedCol, row, col);

                // Continue back on main thread
                runOnUiThread(onComplete);
            }).start();
        }

        private void handleTileTouch(int row, int col) {
            if (seedFalling || isAnimating) return;

            if (selectedRow == -1 && selectedCol == -1) {
                selectedRow = row;
                selectedCol = col;
            } else {
                if (isAdjacent(selectedRow, selectedCol, row, col) && (moves > 0)) {
                    isAnimating = true;

                    final int firstRow = selectedRow;
                    final int firstCol = selectedCol;

                    swapAnimation(firstRow, firstCol, row, col, () -> {
                        boolean[][] toClear = new boolean[rowCount][columnCount];

                        // Only check matches, but do NOT clear the board yet
                        boolean matchFound = markMatches(toClear);

                        if (matchFound) {
                            moves--;
                            // proceed with clearing and cascading
                            handleCascadingMatches();
                        } else {
                            // Swap back tiles safely
                            swapTiles(firstRow, firstCol, row, col); // restore board immediately
                            Canvas canvas = holder.lockCanvas();
                            if (canvas != null) {
                                drawGameBoard(canvas);
                                holder.unlockCanvasAndPost(canvas);
                            }
                            isAnimating = false;
                        }

                        // Reset selection
                        selectedRow = -1;
                        selectedCol = -1;
                    });

                } else {
                    selectedRow = row;
                    selectedCol = col;
                }
            }
        }


        private void animateDropTiles(Runnable onComplete) {
            new Thread(() -> {
                boolean moving;
                do {
                    moving = false;

                    Canvas canvas = holder.lockCanvas();
                    if (canvas == null) break;

                    // Clear canvas
                    Paint paint = new Paint();
                    paint.setColor(Color.WHITE);
                    canvas.drawRect(0, 0, canvas.getWidth(), canvas.getHeight(), paint);

                    // Drop tiles down
                    for (int c = 0; c < columnCount; c++) {
                        for (int r = rowCount - 2; r >= 0; r--) {
                            if (board[r][c] != -1 && board[r + 1][c] == -1) {
                                // Move tile down
                                if (board[r][c] == 5 && r + 1 == rowCount - 1) {
                                    // Seed reached bottom row
                                    seedFalling = true;
                                    seedX = c * tileSize;
                                    seedY = r * tileSize;
                                    seedColumn = c;
                                    board[r + 1][c] = 5;
                                    board[r][c] = -1;
                                } else {
                                    board[r + 1][c] = board[r][c];
                                    board[r][c] = -1;
                                    moving = true;
                                }
                            }
                        }
                    }

                    // Spawn new seed if needed (only once per drop cycle)
                    if (!seedFalling && seedSpawned == 0) {
                        // Collect all columns with empty top
                        List<Integer> emptyColumns = new ArrayList<>();
                        for (int c = 0; c < columnCount; c++) {
                            if (board[0][c] == -1) emptyColumns.add(c);
                        }

                        if (!emptyColumns.isEmpty()) {
                            // Pick a random empty column
                            int randomIndex = (int) (Math.random() * emptyColumns.size());
                            seedColumn = emptyColumns.get(randomIndex);

                            board[0][seedColumn] = 5; // place seed
                            seedX = seedColumn * tileSize;
                            seedY = 0;
                            seedSpawned = 1;
                        }
                    }

                    // Fill empty top tiles with random flowers
                    for (int c = 0; c < columnCount; c++) {
                        if (board[0][c] == -1 && board[0][c] != 5) { // skip seed
                            board[0][c] = (int) (Math.random() * (flowerBitmaps.length - 1));
                            moving = true;
                        }
                    }

                    // Draw the board
                    drawGameBoard(canvas);
                    holder.unlockCanvasAndPost(canvas);

                    try { Thread.sleep(50); } catch (InterruptedException ignored) {}

                } while (moving);

                runOnUiThread(onComplete);
            }).start();
        }

        private void animateSeedFall(Runnable onComplete) {
            new Thread(() -> {
                float targetY = gameBoard.getHeight() - tulip.getHeight();
                float dy = 15;

                // Seed falling animation
                while (seedY < gameBoard.getHeight()) {
                    seedY += dy;

                    Canvas canvas = holder.lockCanvas();
                    if (canvas != null) {
                        drawGameBoard(canvas);
                        canvas.drawBitmap(flowerBitmaps[5], seedX, seedY, null);
                        holder.unlockCanvasAndPost(canvas);
                    }

                    try { Thread.sleep(16); } catch (InterruptedException ignored) {}
                }

                seedFalling = false;
                seedSpawned = 0;
                board[rowCount - 1][seedColumn] = -1;

                // Grow tulip on UI thread
                runOnUiThread(() -> {
                    float fullHeight = tulip.getHeight();
                    float x = seedX - (tulip.getWidth() - tileSize) / 2f;
                    float y = targetY;

                    // Cache current board for smoother animation
                    Bitmap boardCache = Bitmap.createBitmap(gameBoard.getWidth(), gameBoard.getHeight(), Bitmap.Config.ARGB_8888);
                    Canvas cacheCanvas = new Canvas(boardCache);
                    drawGameBoard(cacheCanvas);

                    ValueAnimator animator = ValueAnimator.ofFloat(0, fullHeight);
                    animator.setDuration(1000); // 2s growth
                    animator.setInterpolator(new LinearInterpolator());

                    animator.addUpdateListener(a -> {
                        float growthHeight = (float) a.getAnimatedValue();

                        Canvas canvas = holder.lockCanvas();
                        if (canvas != null) {
                            canvas.drawBitmap(boardCache, 0, 0, null);

                            Rect src = new Rect(0, (int) (fullHeight - growthHeight),
                                    tulip.getWidth(), (int) fullHeight);
                            Rect dest = new Rect((int) x,
                                    (int) (y + fullHeight - growthHeight),
                                    (int) (x + tulip.getWidth()),
                                    (int) (y + fullHeight));
                            canvas.drawBitmap(tulip, src, dest, null);
                            holder.unlockCanvasAndPost(canvas);
                        }
                    });

                    animator.addListener(new android.animation.AnimatorListenerAdapter() {
                        @Override
                        public void onAnimationEnd(android.animation.Animator animation) {
                            tulipX = x;
                            tulipY = y;
                            tulipGrown = true;
                            seedFalling = false;
                            seedSpawned = 0;

                            // Clear bottom tile
                            if (seedColumn >= 0 && seedColumn < columnCount) {
                                board[rowCount - 1][seedColumn] = -1;
                            }

                            // Draw final tulip
                            Canvas canvas = holder.lockCanvas();
                            if (canvas != null) {
                                drawGameBoard(canvas);
                                canvas.drawBitmap(tulip, tulipX, tulipY, null);
                                holder.unlockCanvasAndPost(canvas);
                            }

                            // Drop remaining tiles, then delay level window
                            animateDropTiles(() -> handleCascadingMatches());
                            new android.os.Handler().postDelayed(() -> showLevelWinDialog(), 800);
                        }
                    });

                    animator.start();
                });
            }).start();
        }

        private void handleCascadingMatches() {
            isAnimating = true;
            boolean[][] toClear = new boolean[rowCount][columnCount];

            if (markMatches(toClear)) {
                animateClearTiles(toClear, () -> {
                    animateDropTiles(() -> handleCascadingMatches()); // recursively check for more matches
                });
            } else {
                isAnimating = false; // done
            }
        }

        private void animateClearTiles(boolean[][] toClear, Runnable onComplete) {
            new Thread(() -> {
                int frames = 5;
                for (int f = 0; f < frames; f++) {
                    Canvas canvas = holder.lockCanvas();
                    if (canvas != null) {
                        Paint paint = new Paint();
                        paint.setColor(Color.WHITE);
                        canvas.drawRect(0, 0, canvas.getWidth(), canvas.getWidth(), paint);

                        int[][] tempBoard = new int[rowCount][columnCount];
                        for (int r = 0; r < rowCount; r++) {
                            System.arraycopy(board[r], 0, tempBoard[r], 0, columnCount);
                        }

                        for (int r = 0; r < rowCount; r++) {
                            for (int c = 0; c < columnCount; c++) {
                                if (tempBoard[r][c] >= 0) { // only draw valid tiles
                                    if (toClear[r][c]) {
                                        float alpha = 1 - f / (float) frames;
                                        paint.setAlpha((int)(alpha * 255));
                                        canvas.drawBitmap(flowerBitmaps[tempBoard[r][c]], c * tileSize, r * tileSize, paint);
                                    } else {
                                        canvas.drawBitmap(flowerBitmaps[tempBoard[r][c]], c * tileSize, r * tileSize, null);
                                    }
                                }
                            }
                        }

                        holder.unlockCanvasAndPost(canvas);
                    }

                    try { Thread.sleep(50); } catch (InterruptedException ignored) {}
                }

                // actually remove tiles
                int tilesCleared = 0;
                for (int r = 0; r < rowCount; r++) {
                    for (int c = 0; c < columnCount; c++) {
                        if (toClear[r][c]) {
                            board[r][c] = -1;
                            tilesCleared++;
                        }
                    }
                }
                score += tilesCleared * 10; //10 points per cleared tile;

                runOnUiThread(() -> {
                    progressBar.setProgress(score);
                    updateScore(score);
                });

                runOnUiThread(onComplete);
            }).start();
        }


        private boolean markMatches(boolean[][] toClear) {
            boolean matchFound = false;

            // horizontal
            for (int r = 0; r < rowCount; r++) {
                for (int c = 0; c < columnCount - 2; c++) {
                    int value = board[r][c];
                    if (value == board[r][c + 1] && value == board[r][c + 2]) {
                        matchFound = true;
                        toClear[r][c] = true;
                        toClear[r][c + 1] = true;
                        toClear[r][c + 2] = true;
                    }
                }
            }

            // vertical
            for (int c = 0; c < columnCount; c++) {
                for (int r = 0; r < rowCount - 2; r++) {
                    int value = board[r][c];
                    if (value == board[r + 1][c] && value == board[r + 2][c]) {
                        matchFound = true;
                        toClear[r][c] = true;
                        toClear[r + 1][c] = true;
                        toClear[r + 2][c] = true;
                    }
                }
            }

            return matchFound;
        }

        private void swapTiles(int selectedRow, int selectedCol, int row, int col) {
            int temp = board[selectedRow][selectedCol];
            board[selectedRow][selectedCol] = board[row][col];
            board[row][col] = temp;
        }

        private boolean isAdjacent (int row1, int col1, int row2, int col2) {
            return (Math.abs(row1 - row2) + Math.abs(col1 - col2) == 1);
        }

        private void updateScore(int score){
            scoreText.setText("Score: " + score);
            movesText.setText("Moves: " + moves);

            int max = progressBar.getMax();
            float percent = (float) score / max;

            if (percent >= 0.33f) star1.setImageTintList(ColorStateList.valueOf(Color.parseColor("#FFD700")));
            if (percent >= 0.66f) star2.setImageTintList(ColorStateList.valueOf(Color.parseColor("#FFD700")));
            if (percent >= 1.00f) star3.setImageTintList(ColorStateList.valueOf(Color.parseColor("#FFD700")));

        }

        private void showLevelWinDialog() {
            runOnUiThread(() -> {
                new androidx.appcompat.app.AlertDialog.Builder(LevelActivity.this)
                        .setTitle("Level Complete!")
                        .setMessage("You finished the level!")
                        .setPositiveButton("Next Level", (dialog, which) -> {
                            // Go to next level
                            Intent intent = new Intent(LevelActivity.this, LevelActivity.class);
                            intent.putExtra("LEVEL_NUMBER", level + 1);
                            startActivity(intent);
                            finish();
                        })
                        .setNegativeButton("Retry", (dialog, which) -> {
                            // Restart current level
                            Intent intent = new Intent(LevelActivity.this, LevelActivity.class);
                            intent.putExtra("LEVEL_NUMBER", level);
                            startActivity(intent);
                            finish();
                        })
                        .setCancelable(false)
                        .show();
            });
        }

        private void drawGameBoard(Canvas canvas) {
            canvas.drawColor(Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR); // clear everything to transparent

            Paint tilePaint = new Paint();
            tilePaint.setColor(Color.WHITE);
            canvas.drawRect(0, 0, canvas.getWidth(), canvas.getWidth(), tilePaint);

            for (int r = 0; r < rowCount; r++) {
                for (int c = 0; c < columnCount; c++) {
                    int x = c * tileSize;
                    int y = r * tileSize;
                    int flowerIndex = board[r][c];
                    if (flowerIndex >= 0) {
                        canvas.drawBitmap(flowerBitmaps[flowerIndex], x, y, null);
                    }
                }
            }

            if (tulipGrown) {
                canvas.drawBitmap(tulip, tulipX, tulipY, null);
            }
        }

        @Override
        public void surfaceChanged(@NonNull SurfaceHolder holder, int format, int width, int height) {

        }

        @Override
        public void surfaceCreated(@NonNull SurfaceHolder holder) {
            if (holder.getSurface().isValid()) {
                Canvas canvas = holder.lockCanvas();
                if (canvas != null) {
                    drawGameBoard(canvas);
                    holder.unlockCanvasAndPost(canvas);
                }
            }
        }

        @Override
        public void surfaceDestroyed(@NonNull SurfaceHolder holder) {

        }
    }
